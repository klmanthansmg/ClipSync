import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import javax.swing.Icon;

/**
 * Crisp vector icons drawn with Java2D, so the project needs no image files.
 * Each icon is designed on a 24 x 24 grid and scaled to any size.
 */
public final class Icons {

    private Icons() { }

    public enum Name {
        DASHBOARD, SEND, RECEIVE, LINK, UNLINK, ACTIVITY, CLIPBOARD, COPY, TRASH, SERVER,
        CHECK, ERROR, INFO, WARNING, ARROW_UP, ARROW_DOWN, WIFI, POWER, MONITOR, CLOCK,
        REFRESH, SHIELD, KEYBOARD, CLOSE, LOGO
    }

    /** A Swing Icon (for JLabel etc.). */
    public static Icon of(Name name, int size, Color color) {
        return new Icon() {
            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                paint((Graphics2D) g, name, x, y, size, color);
            }

            @Override
            public int getIconWidth() {
                return size;
            }

            @Override
            public int getIconHeight() {
                return size;
            }
        };
    }

    /** Paints an icon at (x, y) with the given size and colour. */
    public static void paint(Graphics2D g0, Name name, double x, double y, double size, Color color) {
        Graphics2D g = (Graphics2D) g0.create();
        Theme.antialias(g);
        g.translate(x, y);
        g.scale(size / 24.0, size / 24.0);
        g.setColor(color);
        g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

        switch (name) {
            case DASHBOARD:
                rr(g, 3, 3, 7, 7, 2);
                rr(g, 14, 3, 7, 7, 2);
                rr(g, 14, 14, 7, 7, 2);
                rr(g, 3, 14, 7, 7, 2);
                break;
            case SEND:
                line(g, 22, 2, 11, 13);
                poly(g, true, 22, 2, 15, 22, 11, 13, 2, 9);
                break;
            case RECEIVE: {
                Path2D p = new Path2D.Double();
                p.moveTo(2, 12);
                p.lineTo(2, 18);
                p.quadTo(2, 20, 4, 20);
                p.lineTo(20, 20);
                p.quadTo(22, 20, 22, 18);
                p.lineTo(22, 12);
                p.lineTo(18.5, 5);
                p.lineTo(5.5, 5);
                p.closePath();
                g.draw(p);
                poly(g, false, 22, 12, 16, 12, 14, 15, 10, 15, 8, 12, 2, 12);
                break;
            }
            case LINK:
                chain(g);
                break;
            case UNLINK:
                chain(g);
                line(g, 4, 4, 20, 20);
                break;
            case ACTIVITY:
                poly(g, false, 22, 12, 18, 12, 15, 21, 9, 3, 6, 12, 2, 12);
                break;
            case CLIPBOARD:
                rr(g, 4, 4, 16, 18, 3);
                rr(g, 8, 2, 8, 4, 1.5);
                line(g, 8, 12, 16, 12);
                line(g, 8, 16, 13, 16);
                break;
            case COPY: {
                rr(g, 9, 9, 13, 13, 2.5);
                Path2D p = new Path2D.Double();
                p.moveTo(5, 15);
                p.lineTo(4, 15);
                p.quadTo(2, 15, 2, 13);
                p.lineTo(2, 4);
                p.quadTo(2, 2, 4, 2);
                p.lineTo(13, 2);
                p.quadTo(15, 2, 15, 4);
                p.lineTo(15, 5);
                g.draw(p);
                break;
            }
            case TRASH: {
                line(g, 3, 6, 21, 6);
                Path2D p = new Path2D.Double();
                p.moveTo(19, 6);
                p.lineTo(18, 20);
                p.quadTo(17.8, 22, 16, 22);
                p.lineTo(8, 22);
                p.quadTo(6.2, 22, 6, 20);
                p.lineTo(5, 6);
                p.moveTo(9, 6);
                p.lineTo(9, 3.5);
                p.quadTo(9, 2, 10.5, 2);
                p.lineTo(13.5, 2);
                p.quadTo(15, 2, 15, 3.5);
                p.lineTo(15, 6);
                g.draw(p);
                line(g, 10, 11, 10, 17);
                line(g, 14, 11, 14, 17);
                break;
            }
            case SERVER:
                rr(g, 2, 3, 20, 8, 2);
                rr(g, 2, 13, 20, 8, 2);
                dot(g, 6.5, 7, 1.2);
                dot(g, 6.5, 17, 1.2);
                line(g, 11, 7, 17, 7);
                line(g, 11, 17, 17, 17);
                break;
            case CHECK:
                circle(g, 12, 12, 10);
                poly(g, false, 8, 12.5, 11, 15.5, 16.5, 9);
                break;
            case ERROR:
                circle(g, 12, 12, 10);
                line(g, 15, 9, 9, 15);
                line(g, 9, 9, 15, 15);
                break;
            case INFO:
                circle(g, 12, 12, 10);
                line(g, 12, 16, 12, 11.5);
                dot(g, 12, 8, 1.3);
                break;
            case WARNING:
                poly(g, true, 12, 3, 22, 20, 2, 20);
                line(g, 12, 9.5, 12, 13.5);
                dot(g, 12, 16.8, 1.3);
                break;
            case ARROW_UP:
                line(g, 12, 19, 12, 5);
                poly(g, false, 5, 12, 12, 5, 19, 12);
                break;
            case ARROW_DOWN:
                line(g, 12, 5, 12, 19);
                poly(g, false, 19, 12, 12, 19, 5, 12);
                break;
            case WIFI:
                g.draw(new Arc2D.Double(12 - 5, 21 - 5, 10, 10, 60, 60, Arc2D.OPEN));
                g.draw(new Arc2D.Double(12 - 10, 21 - 10, 20, 20, 60, 60, Arc2D.OPEN));
                g.draw(new Arc2D.Double(12 - 15, 21 - 15, 30, 30, 60, 60, Arc2D.OPEN));
                dot(g, 12, 20, 1.5);
                break;
            case POWER:
                g.draw(new Arc2D.Double(4, 5, 16, 16, 120, 300, Arc2D.OPEN));
                line(g, 12, 2, 12, 11);
                break;
            case MONITOR:
                rr(g, 2, 3, 20, 14, 2);
                line(g, 8, 21, 16, 21);
                line(g, 12, 17, 12, 21);
                break;
            case CLOCK:
                circle(g, 12, 12, 10);
                poly(g, false, 12, 6.5, 12, 12, 15.5, 14);
                break;
            case REFRESH:
                g.draw(new Arc2D.Double(4, 4, 16, 16, 20, 150, Arc2D.OPEN));
                g.draw(new Arc2D.Double(4, 4, 16, 16, 200, 150, Arc2D.OPEN));
                poly(g, false, 2.5, 6.8, 4.1, 10.8, 8.2, 9.4);
                poly(g, false, 21.5, 17.2, 19.9, 13.2, 15.8, 14.6);
                break;
            case SHIELD: {
                Path2D p = new Path2D.Double();
                p.moveTo(12, 22);
                p.quadTo(20, 18, 20, 12);
                p.lineTo(20, 5);
                p.lineTo(12, 2);
                p.lineTo(4, 5);
                p.lineTo(4, 12);
                p.quadTo(4, 18, 12, 22);
                p.closePath();
                g.draw(p);
                poly(g, false, 9, 12, 11, 14, 15, 10);
                break;
            }
            case KEYBOARD:
                rr(g, 2, 6, 20, 12, 2);
                dot(g, 6, 10, 0.9);
                dot(g, 10, 10, 0.9);
                dot(g, 14, 10, 0.9);
                dot(g, 18, 10, 0.9);
                line(g, 7, 14, 17, 14);
                break;
            case CLOSE:
                line(g, 18, 6, 6, 18);
                line(g, 6, 6, 18, 18);
                break;
            case LOGO:
                rr(g, 4, 4, 16, 18, 3);
                rr(g, 8, 2, 8, 4, 1.5);
                line(g, 8, 11.5, 16, 11.5);
                poly(g, false, 13.6, 9.3, 16, 11.5, 13.6, 13.7);
                line(g, 16, 17, 8, 17);
                poly(g, false, 10.4, 14.8, 8, 17, 10.4, 19.2);
                break;
            default:
                break;
        }
        g.dispose();
    }

    /** The ClipSync logo: white glyph on a purple-to-blue rounded square. */
    public static void paintLogo(Graphics2D g0, int x, int y, int size) {
        Graphics2D g = (Graphics2D) g0.create();
        Theme.antialias(g);
        g.setPaint(new GradientPaint(x, y, Theme.PURPLE, x + size, y + size, Theme.BLUE));
        g.fill(new RoundRectangle2D.Double(x, y, size, size, size * 0.6, size * 0.6));
        double inner = size * 0.6;
        paint(g, Name.LOGO, x + (size - inner) / 2.0, y + (size - inner) / 2.0, inner, Color.WHITE);
        g.dispose();
    }

    /** Window/taskbar icons in several sizes. */
    public static List<Image> appIcons() {
        List<Image> images = new ArrayList<>();
        for (int s : new int[] {16, 24, 32, 48, 64, 128, 256}) {
            BufferedImage img = new BufferedImage(s, s, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = img.createGraphics();
            paintLogo(g, 0, 0, s);
            g.dispose();
            images.add(img);
        }
        return images;
    }

    // ---- small drawing helpers ----

    private static void chain(Graphics2D g) {
        Graphics2D c = (Graphics2D) g.create();
        c.rotate(Math.toRadians(-45), 12, 12);
        c.draw(new RoundRectangle2D.Double(2.5, 8.5, 11, 7, 7, 7));
        c.draw(new RoundRectangle2D.Double(10.5, 8.5, 11, 7, 7, 7));
        c.dispose();
    }

    private static void line(Graphics2D g, double x1, double y1, double x2, double y2) {
        g.draw(new Line2D.Double(x1, y1, x2, y2));
    }

    private static void rr(Graphics2D g, double x, double y, double w, double h, double r) {
        g.draw(new RoundRectangle2D.Double(x, y, w, h, r * 2, r * 2));
    }

    private static void circle(Graphics2D g, double cx, double cy, double r) {
        g.draw(new Ellipse2D.Double(cx - r, cy - r, r * 2, r * 2));
    }

    private static void dot(Graphics2D g, double cx, double cy, double r) {
        g.fill(new Ellipse2D.Double(cx - r, cy - r, r * 2, r * 2));
    }

    private static void poly(Graphics2D g, boolean close, double... p) {
        Path2D path = new Path2D.Double();
        path.moveTo(p[0], p[1]);
        for (int i = 2; i < p.length; i += 2) {
            path.lineTo(p[i], p[i + 1]);
        }
        if (close) {
            path.closePath();
        }
        g.draw(path);
    }
}
