import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.LayoutManager;
import java.awt.Rectangle;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.JViewport;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicScrollBarUI;
import javax.swing.text.JTextComponent;

/**
 * Small "UI kit": reusable factory methods and components, so every screen
 * uses the same labels, cards, inputs and layouts (and no code is repeated).
 */
public final class UiKit {

    private UiKit() { }

    // ===================================================================== labels

    public static JLabel label(String text, Font font, Color color) {
        JLabel l = new JLabel(text);
        l.setFont(font);
        l.setForeground(color);
        return l;
    }

    public static JLabel title(String text) {
        return label(text, Theme.font(Font.BOLD, 15.5f), Theme.TEXT);
    }

    public static JLabel body(String text) {
        return label(text, Theme.font(Font.PLAIN, 13), Theme.TEXT_2);
    }

    public static JLabel small(String text) {
        return label(text, Theme.font(Font.PLAIN, 12), Theme.MUTED);
    }

    /** Small upper-case heading, e.g. "THIS DEVICE". */
    public static JLabel caption(String text) {
        return label(text.toUpperCase(), Theme.font(Font.BOLD, 10.5f), Theme.MUTED);
    }

    // ===================================================================== layouts

    /** Children stacked vertically, each as wide as the container. */
    public static JPanel vstack(int gap, JComponent... children) {
        JPanel p = transparent(new StackLayout(gap));
        for (JComponent c : children) {
            p.add(c);
        }
        return p;
    }

    /** Children side by side with equal widths. */
    public static JPanel row(int gap, JComponent... children) {
        JPanel p = transparent(new GridLayout(1, children.length, gap, 0));
        for (JComponent c : children) {
            p.add(c);
        }
        return p;
    }

    /** Children side by side at their natural widths, vertically centred. */
    public static JPanel hbox(int gap, JComponent... children) {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.X_AXIS));
        p.setOpaque(false);
        for (int i = 0; i < children.length; i++) {
            if (i > 0) {
                p.add(Box.createHorizontalStrut(gap));
            }
            children[i].setAlignmentY(0.5f);
            p.add(children[i]);
        }
        return p;
    }

    /** Centres a component vertically (useful in BorderLayout.EAST/WEST). */
    public static JPanel centerV(JComponent c) {
        JPanel p = transparent(new GridBagLayout());
        p.add(c);
        return p;
    }

    public static JPanel transparent(LayoutManager layout) {
        JPanel p = new JPanel(layout);
        p.setOpaque(false);
        return p;
    }

    // ===================================================================== cards

    public static RoundedPanel card() {
        return new RoundedPanel(new BorderLayout(0, 16), Theme.CARD, 18);
    }

    /** Icon tile + title + subtitle on the left, optional component on the right. */
    public static JPanel cardHeader(IconTile tile, String title, String subtitle, JComponent trailing) {
        JPanel header = transparent(new BorderLayout(14, 0));
        if (tile != null) {
            header.add(centerV(tile), BorderLayout.WEST);
        }
        JPanel text = transparent(new GridLayout(subtitle == null ? 1 : 2, 1, 0, 2));
        text.add(title(title));
        if (subtitle != null) {
            text.add(body(subtitle));
        }
        header.add(text, BorderLayout.CENTER);
        if (trailing != null) {
            header.add(centerV(trailing), BorderLayout.EAST);
        }
        return header;
    }

    /** A page that scrolls vertically when the window is small. */
    public static JScrollPane page(JComponent content) {
        ScrollablePanel holder = new ScrollablePanel(new BorderLayout());
        holder.setBorder(new EmptyBorder(4, 28, 28, 28));
        holder.add(content, BorderLayout.NORTH);
        return scroll(holder);
    }

    // ===================================================================== inputs

    /** Applies the dark input style to any text component. */
    public static void styleText(JTextComponent t) {
        t.setOpaque(false);
        t.setForeground(Theme.TEXT);
        t.setCaretColor(Theme.TEXT);
        t.setSelectionColor(Theme.alpha(Theme.PURPLE, 130));
        t.setSelectedTextColor(Color.WHITE);
        t.setDisabledTextColor(Theme.MUTED);
        t.setFont(Theme.font(Font.PLAIN, 13.5f));
    }

    /**
     * Wraps an input in a rounded box whose border lights up when the input has focus.
     */
    public static RoundedPanel inputBox(JComponent content, JComponent focusSource) {
        RoundedPanel box = new RoundedPanel(new BorderLayout(), Theme.INPUT, 12);
        box.setBorder(new EmptyBorder(1, 1, 1, 1));
        box.add(content, BorderLayout.CENTER);
        focusSource.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                box.setBorderColor(Theme.alpha(Theme.PURPLE, 210));
            }

            @Override
            public void focusLost(FocusEvent e) {
                box.setBorderColor(Theme.BORDER);
            }
        });
        return box;
    }

    /** A labelled text field ("Port" above the box). */
    public static JPanel formField(String labelText, HintTextField field) {
        RoundedPanel box = inputBox(field, field);
        box.setPreferredSize(new Dimension(120, 42));
        JPanel p = transparent(new BorderLayout(0, 7));
        p.add(label(labelText, Theme.font(Font.BOLD, 12), Theme.TEXT_2), BorderLayout.NORTH);
        p.add(box, BorderLayout.CENTER);
        return p;
    }

    /** Dark scroll pane with slim rounded scroll bars. */
    public static JScrollPane scroll(JComponent view) {
        JScrollPane sp = new JScrollPane(view);
        sp.setBorder(BorderFactory.createEmptyBorder());
        sp.setViewportBorder(null);
        sp.setOpaque(false);
        sp.getViewport().setOpaque(false);
        sp.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        JScrollBar bar = sp.getVerticalScrollBar();
        bar.setUI(new SlimScrollBarUI());
        bar.setOpaque(false);
        bar.setPreferredSize(new Dimension(10, 0));
        bar.setUnitIncrement(18);
        return sp;
    }

    // ===================================================================== misc

    /** Centred empty-state message with a soft illustration. */
    public static JPanel emptyState(Icons.Name icon, String title, String subtitle) {
        JPanel inner = new JPanel();
        inner.setLayout(new BoxLayout(inner, BoxLayout.Y_AXIS));
        inner.setOpaque(false);
        EmptyIllustration art = new EmptyIllustration(icon);
        art.setAlignmentX(0.5f);
        JLabel t = title(title);
        t.setAlignmentX(0.5f);
        JLabel s = label("<html><div style='text-align:center'>" + subtitle + "</div></html>",
                Theme.font(Font.PLAIN, 12.5f), Theme.MUTED);
        s.setHorizontalAlignment(SwingConstants.CENTER);
        s.setAlignmentX(0.5f);
        inner.add(art);
        inner.add(Box.createVerticalStrut(14));
        inner.add(t);
        inner.add(Box.createVerticalStrut(6));
        inner.add(s);
        JPanel outer = transparent(new GridBagLayout());
        outer.setBorder(new EmptyBorder(26, 10, 26, 10));
        outer.add(inner);
        return outer;
    }

    /** Draws a rotating loading arc. */
    public static void paintSpinner(Graphics2D g, double cx, double cy, double r, int angle, Color color) {
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.antialias(g2);
        g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(Theme.alpha(color, 60));
        g2.draw(new Ellipse2D.Double(cx - r, cy - r, r * 2, r * 2));
        g2.setColor(color);
        g2.draw(new Arc2D.Double(cx - r, cy - r, r * 2, r * 2, -angle, 100, Arc2D.OPEN));
        g2.dispose();
    }

    // ===================================================================== components

    /** Coloured rounded square with an icon in the middle. */
    public static class IconTile extends JComponent {
        private Icons.Name icon;
        private Color color;
        private final int size;

        public IconTile(Icons.Name icon, Color color, int size) {
            this.icon = icon;
            this.color = color;
            this.size = size;
            Dimension d = new Dimension(size, size);
            setPreferredSize(d);
            setMinimumSize(d);
            setMaximumSize(d);
        }

        public void set(Icons.Name icon, Color color) {
            this.icon = icon;
            this.color = color;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.antialias(g2);
            int x = (getWidth() - size) / 2;
            int y = (getHeight() - size) / 2;
            RoundRectangle2D r = new RoundRectangle2D.Float(x, y, size - 1, size - 1, size * 0.34f, size * 0.34f);
            g2.setColor(Theme.alpha(color, 38));
            g2.fill(r);
            g2.setColor(Theme.alpha(color, 70));
            g2.draw(r);
            double iconSize = size * 0.48;
            Icons.paint(g2, icon, x + (size - iconSize) / 2, y + (size - iconSize) / 2, iconSize, color);
            g2.dispose();
        }
    }

    /** Soft concentric circles behind an icon, for empty states. */
    static class EmptyIllustration extends JComponent {
        private final Icons.Name icon;

        EmptyIllustration(Icons.Name icon) {
            this.icon = icon;
            Dimension d = new Dimension(96, 96);
            setPreferredSize(d);
            setMaximumSize(d);
            setMinimumSize(d);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.antialias(g2);
            double cx = getWidth() / 2.0;
            double cy = getHeight() / 2.0;
            g2.setColor(Theme.alpha(Theme.PURPLE, 18));
            g2.fill(new Ellipse2D.Double(cx - 46, cy - 46, 92, 92));
            g2.setColor(Theme.alpha(Theme.BLUE, 30));
            g2.fill(new Ellipse2D.Double(cx - 32, cy - 32, 64, 64));
            g2.setColor(Theme.alpha(Theme.PURPLE, 90));
            g2.draw(new Ellipse2D.Double(cx - 32, cy - 32, 64, 64));
            Icons.paint(g2, icon, cx - 14, cy - 14, 28, new Color(0xB9C3FF));
            g2.dispose();
        }
    }

    /** Text field that shows a grey hint while empty. */
    public static class HintTextField extends JTextField {
        private final String hint;

        public HintTextField(String text, String hint) {
            super(text);
            this.hint = hint;
            styleText(this);
            setBorder(new EmptyBorder(0, 12, 0, 12));
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (getText().isEmpty() && hint != null) {
                Graphics2D g2 = (Graphics2D) g.create();
                Theme.antialias(g2);
                g2.setColor(Theme.MUTED);
                g2.setFont(getFont());
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(hint, getInsets().left, (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
                g2.dispose();
            }
        }
    }

    /** Multi-line text area that shows a grey hint while empty. */
    public static class HintTextArea extends JTextArea {
        private final String hint;

        public HintTextArea(String hint) {
            this.hint = hint;
            styleText(this);
            setLineWrap(true);
            setWrapStyleWord(true);
            setBorder(new EmptyBorder(14, 16, 14, 16));
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (getText().isEmpty() && hint != null) {
                Graphics2D g2 = (Graphics2D) g.create();
                Theme.antialias(g2);
                g2.setColor(Theme.MUTED);
                g2.setFont(getFont());
                Insets in = getInsets();
                g2.drawString(hint, in.left, in.top + g2.getFontMetrics().getAscent());
                g2.dispose();
            }
        }
    }

    /** Panel inside a scroll pane that always matches the viewport width. */
    static class ScrollablePanel extends JPanel implements Scrollable {
        ScrollablePanel(LayoutManager layout) {
            super(layout);
            setOpaque(false);
        }

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle r, int orientation, int direction) {
            return 18;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle r, int orientation, int direction) {
            return Math.max(r.height - 40, 40);
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return getParent() instanceof JViewport && getParent().getHeight() > getPreferredSize().height;
        }
    }

    /** Vertical layout: every child gets the full width and its preferred height. */
    static class StackLayout implements LayoutManager {
        private final int gap;

        StackLayout(int gap) {
            this.gap = gap;
        }

        @Override
        public void addLayoutComponent(String name, Component comp) { }

        @Override
        public void removeLayoutComponent(Component comp) { }

        @Override
        public Dimension preferredLayoutSize(Container parent) {
            Insets in = parent.getInsets();
            int width = 0;
            int height = 0;
            int visible = 0;
            for (Component c : parent.getComponents()) {
                if (!c.isVisible()) {
                    continue;
                }
                Dimension d = c.getPreferredSize();
                width = Math.max(width, d.width);
                height += d.height;
                visible++;
            }
            height += Math.max(0, visible - 1) * gap;
            return new Dimension(width + in.left + in.right, height + in.top + in.bottom);
        }

        @Override
        public Dimension minimumLayoutSize(Container parent) {
            Dimension pref = preferredLayoutSize(parent);
            return new Dimension(0, pref.height);
        }

        @Override
        public void layoutContainer(Container parent) {
            Insets in = parent.getInsets();
            int width = parent.getWidth() - in.left - in.right;
            int y = in.top;
            for (Component c : parent.getComponents()) {
                if (!c.isVisible()) {
                    continue;
                }
                int h = c.getPreferredSize().height;
                c.setBounds(in.left, y, width, h);
                y += h + gap;
            }
        }
    }

    /** Thin, rounded scroll bar without arrow buttons. */
    static class SlimScrollBarUI extends BasicScrollBarUI {
        @Override
        protected void configureScrollBarColors() {
            thumbColor = Theme.BORDER_HI;
            trackColor = new Color(0, 0, 0, 0);
        }

        @Override
        protected JButton createDecreaseButton(int orientation) {
            return zeroButton();
        }

        @Override
        protected JButton createIncreaseButton(int orientation) {
            return zeroButton();
        }

        private static JButton zeroButton() {
            JButton b = new JButton();
            Dimension zero = new Dimension(0, 0);
            b.setPreferredSize(zero);
            b.setMinimumSize(zero);
            b.setMaximumSize(zero);
            return b;
        }

        @Override
        protected void paintTrack(Graphics g, JComponent c, Rectangle r) {
            // transparent track
        }

        @Override
        protected void paintThumb(Graphics g, JComponent c, Rectangle r) {
            if (r.isEmpty() || !scrollbar.isEnabled()) {
                return;
            }
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.antialias(g2);
            g2.setColor(isThumbRollover() ? new Color(0x4A568C) : Theme.BORDER_HI);
            g2.fill(new RoundRectangle2D.Float(r.x + 2, r.y + 2, r.width - 4, r.height - 4, 8, 8));
            g2.dispose();
        }
    }
}
