import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import javax.swing.JComponent;
import javax.swing.Timer;

/**
 * A rounded "pill" that shows a status, e.g. a green dot + "Connected".
 * With pulse = true the dot gently pulses (used for "Connecting…").
 */
public class StatusBadge extends JComponent {

    private static final int HEIGHT = 26;

    private String text;
    private Color color;
    private final boolean showDot;
    private boolean pulse;
    private float phase;
    private final Timer timer;

    public StatusBadge(String text, Color color, boolean showDot) {
        this.text = text;
        this.color = color;
        this.showDot = showDot;
        setFont(Theme.font(Font.BOLD, 12));
        setAlignmentY(0.5f);
        timer = new Timer(40, e -> {
            phase = (phase + 0.04f) % 1f;
            repaint();
        });
    }

    public void setStatus(String text, Color color, boolean pulse) {
        this.text = text;
        this.color = color;
        this.pulse = pulse;
        if (pulse && isDisplayable()) {
            timer.start();
        } else {
            timer.stop();
        }
        revalidate();
        repaint();
    }

    @Override
    public void addNotify() {
        super.addNotify();
        if (pulse) {
            timer.start();
        }
    }

    @Override
    public void removeNotify() {
        timer.stop();
        super.removeNotify();
    }

    @Override
    public Dimension getPreferredSize() {
        FontMetrics fm = getFontMetrics(getFont());
        return new Dimension(fm.stringWidth(text) + (showDot ? 34 : 22), HEIGHT);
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
        int w = getPreferredSize().width;
        int x0 = getWidth() - w;          // right-align when stretched
        int y0 = (getHeight() - HEIGHT) / 2;
        RoundRectangle2D pill = new RoundRectangle2D.Float(x0 + 0.5f, y0 + 0.5f, w - 1.5f, HEIGHT - 1.5f,
                HEIGHT, HEIGHT);
        g2.setColor(Theme.alpha(color, 32));
        g2.fill(pill);
        g2.setColor(Theme.alpha(color, 95));
        g2.draw(pill);

        int textX = x0 + 11;
        double cy = y0 + HEIGHT / 2.0;
        if (showDot) {
            double cx = x0 + 14;
            if (pulse) {
                double r = 4 + 5 * phase;
                g2.setColor(Theme.alpha(color, (int) (110 * (1 - phase))));
                g2.fill(new Ellipse2D.Double(cx - r, cy - r, r * 2, r * 2));
            }
            g2.setColor(color);
            g2.fill(new Ellipse2D.Double(cx - 4, cy - 4, 8, 8));
            textX = x0 + 24;
        }
        g2.setFont(getFont());
        FontMetrics fm = g2.getFontMetrics();
        g2.setColor(showDot ? Theme.TEXT : color.brighter());
        g2.drawString(text, textX, (int) (cy + (fm.getAscent() - fm.getDescent()) / 2.0));
        g2.dispose();
    }
}
