import java.awt.Color;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import javax.swing.BorderFactory;
import javax.swing.ToolTipManager;
import javax.swing.UIManager;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.ColorUIResource;

/**
 * Every colour and font used by ClipSync lives here, so the whole application
 * looks consistent and the design can be changed in one place.
 */
public final class Theme {

    private Theme() { }

    // ---- Background layers (darkest to lightest) ----
    public static final Color BG = new Color(0x0A0F1F);
    public static final Color SIDEBAR = new Color(0x0D1327);
    public static final Color CARD = new Color(0x131A30);
    public static final Color CARD_RAISED = new Color(0x1A2240);
    public static final Color INPUT = new Color(0x0E1428);
    public static final Color BORDER = new Color(0x222B48);
    public static final Color BORDER_HI = new Color(0x313C66);

    // ---- Accent colours (purple -> electric blue gradient) ----
    public static final Color PURPLE = new Color(0x7C5CFF);
    public static final Color BLUE = new Color(0x2E8BFF);
    public static final Color CYAN = new Color(0x38BDF8);

    // ---- Text ----
    public static final Color TEXT = new Color(0xE9EDF9);
    public static final Color TEXT_2 = new Color(0xA4AECB);
    public static final Color MUTED = new Color(0x6A7497);

    // ---- Status colours ----
    public static final Color GREEN = new Color(0x22C55E);
    public static final Color RED = new Color(0xF15A67);
    public static final Color YELLOW = new Color(0xF5B83D);
    public static final Color GRAY = new Color(0x7B86A8);

    public static final String FONT_FAMILY = pick(Font.SANS_SERIF,
            "Segoe UI", "Inter", "SF Pro Text", "Helvetica Neue", "Ubuntu", "Cantarell", "Noto Sans", "DejaVu Sans");
    public static final String MONO_FAMILY = pick(Font.MONOSPACED,
            "Cascadia Mono", "JetBrains Mono", "Consolas", "SF Mono", "Menlo", "Ubuntu Mono", "DejaVu Sans Mono");

    public static Font font(int style, float size) {
        return new Font(FONT_FAMILY, style, 12).deriveFont(style, size);
    }

    public static Font mono(int style, float size) {
        return new Font(MONO_FAMILY, style, 12).deriveFont(style, size);
    }

    /** Same colour with transparency (0 = invisible, 255 = solid). */
    public static Color alpha(Color c, int alpha) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), alpha);
    }

    /** Smooth edges for shapes and text. */
    public static void antialias(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
    }

    /** Global Swing defaults (tooltips, dialogs). Called once at start-up. */
    public static void installDefaults() {
        UIManager.put("ToolTip.background", new ColorUIResource(CARD_RAISED));
        UIManager.put("ToolTip.foreground", new ColorUIResource(TEXT));
        UIManager.put("ToolTip.font", font(Font.PLAIN, 12));
        UIManager.put("ToolTip.border", BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_HI), new EmptyBorder(6, 10, 6, 10)));
        UIManager.put("Panel.background", new ColorUIResource(BG));
        UIManager.put("TitlePane.unifiedBackground", Boolean.TRUE);
        ToolTipManager.sharedInstance().setInitialDelay(450);
    }

    private static String pick(String fallback, String... preferred) {
        try {
            Set<String> installed = new HashSet<>(Arrays.asList(
                    GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
            for (String name : preferred) {
                if (installed.contains(name)) {
                    return name;
                }
            }
        } catch (Exception ignored) {
            // headless or unusual system: use the fallback
        }
        return fallback;
    }
}
