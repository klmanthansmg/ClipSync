import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.Shape;
import java.awt.geom.RoundRectangle2D;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;

/** A panel with rounded corners, a fill colour and an optional thin border (used for "cards"). */
public class RoundedPanel extends JPanel {

    private Color fill;
    private Color borderColor = Theme.BORDER;
    private int arc;

    public RoundedPanel(LayoutManager layout, Color fill, int arc) {
        super(layout);
        this.fill = fill;
        this.arc = arc;
        setOpaque(false);
        setBorder(new EmptyBorder(20, 22, 20, 22));
    }

    public void setFill(Color fill) {
        this.fill = fill;
        repaint();
    }

    /** null = no border line. */
    public void setBorderColor(Color color) {
        this.borderColor = color;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.antialias(g2);
        Shape shape = new RoundRectangle2D.Float(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
        paintBackground(g2, shape);
        if (borderColor != null) {
            g2.setColor(borderColor);
            g2.draw(shape);
        }
        g2.dispose();
    }

    /** Subclasses can override this to paint gradients or decorations. */
    protected void paintBackground(Graphics2D g2, Shape shape) {
        if (fill != null) {
            g2.setColor(fill);
            g2.fill(shape);
        }
    }
}
