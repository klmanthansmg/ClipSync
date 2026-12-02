import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.RoundRectangle2D;
import javax.swing.JButton;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;

/**
 * Rounded button with an icon, hover/pressed effects and a loading spinner.
 * The whole button is painted by hand so it looks the same on every operating system.
 */
public class ModernButton extends JButton {

    public enum Style { PRIMARY, SECONDARY, GHOST, DANGER, LIGHT, GLASS }

    private static final int HEIGHT = 38;
    private static final int ICON = 16;
    private static final int GAP = 8;
    private static final int PAD = 16;

    private Style style;
    private Icons.Name iconName;
    private boolean loading;
    private String normalText;
    private int angle;
    private final Timer spinner;

    public ModernButton(String text, Icons.Name icon, Style style) {
        super(text);
        this.iconName = icon;
        this.style = style;
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
        setRolloverEnabled(true);
        setBorder(new EmptyBorder(0, 0, 0, 0));
        setFont(Theme.font(Font.BOLD, 13));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setAlignmentY(0.5f);
        spinner = new Timer(16, e -> {
            angle = (angle + 9) % 360;
            repaint();
        });
    }

    public void setStyle(Style style) {
        this.style = style;
        repaint();
    }

    public void setIconName(Icons.Name name) {
        this.iconName = name;
        revalidate();
        repaint();
    }

    /** Shows a spinner and disables the button while work is in progress. */
    public void setLoading(boolean on, String loadingText) {
        if (on == loading) {
            return;
        }
        loading = on;
        if (on) {
            normalText = getText();
            if (loadingText != null) {
                setText(loadingText);
            }
            setEnabled(false);
            spinner.start();
        } else {
            spinner.stop();
            if (normalText != null) {
                setText(normalText);
            }
            normalText = null;
            setEnabled(true);
        }
        revalidate();
        repaint();
    }

    public boolean isLoading() {
        return loading;
    }

    @Override
    public Dimension getPreferredSize() {
        FontMetrics fm = getFontMetrics(getFont());
        String text = getText();
        int textWidth = (text == null || text.isEmpty()) ? 0 : fm.stringWidth(text);
        boolean hasIcon = iconName != null || loading;
        if (textWidth == 0) {
            return new Dimension(HEIGHT, HEIGHT); // square icon-only button
        }
        int width = PAD * 2 + textWidth + (hasIcon ? ICON + GAP : 0);
        return new Dimension(width, HEIGHT);
    }

    @Override
    public Dimension getMinimumSize() {
        return getPreferredSize();
    }

    @Override
    public Dimension getMaximumSize() {
        return getPreferredSize();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.antialias(g2);
        int w = getWidth();
        int h = getHeight();
        boolean hover = isEnabled() && getModel().isRollover();
        boolean pressed = getModel().isPressed();
        if (!isEnabled() && !loading) {
            g2.setComposite(AlphaComposite.SrcOver.derive(0.42f));
        }
        Shape shape = new RoundRectangle2D.Float(0.5f, 0.5f, w - 1.5f, h - 1.5f, 12, 12);
        Color fg;
        switch (style) {
            case PRIMARY:
                g2.setPaint(new GradientPaint(0, 0, Theme.PURPLE, w, h, Theme.BLUE));
                g2.fill(shape);
                if (hover) {
                    g2.setColor(new Color(255, 255, 255, 30));
                    g2.fill(shape);
                }
                fg = Color.WHITE;
                break;
            case DANGER:
                g2.setColor(Theme.alpha(Theme.RED, hover ? 56 : 34));
                g2.fill(shape);
                g2.setColor(Theme.alpha(Theme.RED, 130));
                g2.draw(shape);
                fg = new Color(0xFFA3AB);
                break;
            case LIGHT:
                g2.setColor(hover ? new Color(0xEEF0FF) : Color.WHITE);
                g2.fill(shape);
                fg = new Color(0x22195A);
                break;
            case GLASS:
                g2.setColor(new Color(255, 255, 255, hover ? 48 : 28));
                g2.fill(shape);
                g2.setColor(new Color(255, 255, 255, 80));
                g2.draw(shape);
                fg = Color.WHITE;
                break;
            case GHOST:
                if (hover) {
                    g2.setColor(new Color(255, 255, 255, 16));
                    g2.fill(shape);
                }
                fg = hover ? Theme.TEXT : Theme.TEXT_2;
                break;
            case SECONDARY:
            default:
                g2.setColor(hover ? new Color(0x232C52) : Theme.CARD_RAISED);
                g2.fill(shape);
                g2.setColor(hover ? new Color(0x45528A) : Theme.BORDER_HI);
                g2.draw(shape);
                fg = Theme.TEXT;
                break;
        }
        if (pressed) {
            g2.setColor(new Color(0, 0, 0, 45));
            g2.fill(shape);
        }
        if (isFocusOwner() && style != Style.GHOST) { // keyboard focus ring
            g2.setColor(Theme.alpha(Theme.CYAN, 140));
            g2.setStroke(new BasicStroke(1.5f));
            g2.draw(new RoundRectangle2D.Float(1.5f, 1.5f, w - 3.5f, h - 3.5f, 10, 10));
        }

        // ---- icon + text, centred ----
        g2.setFont(getFont());
        FontMetrics fm = g2.getFontMetrics();
        String text = getText();
        int textWidth = (text == null || text.isEmpty()) ? 0 : fm.stringWidth(text);
        boolean hasIcon = iconName != null || loading;
        int contentWidth = textWidth + (hasIcon ? ICON : 0) + (hasIcon && textWidth > 0 ? GAP : 0);
        int x = (w - contentWidth) / 2;
        int cy = h / 2;
        if (loading) {
            UiKit.paintSpinner(g2, x + ICON / 2.0, cy, 6.5, angle, fg);
        } else if (iconName != null) {
            Icons.paint(g2, iconName, x, cy - ICON / 2.0, ICON, fg);
        }
        if (hasIcon) {
            x += ICON + (textWidth > 0 ? GAP : 0);
        }
        if (textWidth > 0) {
            g2.setColor(fg);
            g2.drawString(text, x, cy + (fm.getAscent() - fm.getDescent()) / 2);
        }
        g2.dispose();
    }
}
