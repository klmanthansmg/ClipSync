import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dialog;
import java.awt.Font;
import java.awt.GraphicsDevice;
import java.awt.Window;
import java.awt.event.KeyEvent;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;

/** Dark, rounded confirmation dialog that matches the rest of the app. */
public final class Dialogs {

    private Dialogs() { }

    /**
     * Shows a modal Yes/Cancel dialog.
     * Enter = confirm, Esc = cancel.
     *
     * @return true if the user clicked the confirm button
     */
    public static boolean confirm(Component parent, String title, String message, String confirmText,
                                  boolean danger) {
        Window owner = parent instanceof Window ? (Window) parent : SwingUtilities.getWindowAncestor(parent);
        JDialog dialog = new JDialog(owner, title, Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setUndecorated(true);

        boolean translucent = owner != null && owner.getGraphicsConfiguration().getDevice()
                .isWindowTranslucencySupported(GraphicsDevice.WindowTranslucency.PERPIXEL_TRANSLUCENT);
        if (translucent) {
            dialog.setBackground(new Color(0, 0, 0, 0));
        }

        final boolean[] result = {false};

        RoundedPanel root = new RoundedPanel(new BorderLayout(0, 20), Theme.CARD_RAISED, translucent ? 20 : 0);
        root.setBorderColor(Theme.BORDER_HI);
        root.setBorder(new EmptyBorder(24, 24, 20, 24));

        Color tone = danger ? Theme.RED : Theme.BLUE;
        JPanel header = UiKit.transparent(new BorderLayout(14, 0));
        JPanel iconHolder = UiKit.transparent(new BorderLayout());
        iconHolder.add(new UiKit.IconTile(danger ? Icons.Name.WARNING : Icons.Name.INFO, tone, 42), BorderLayout.NORTH);
        header.add(iconHolder, BorderLayout.WEST);

        JPanel text = UiKit.transparent(new BorderLayout(0, 6));
        text.add(UiKit.title(title), BorderLayout.NORTH);
        JTextArea body = new JTextArea(message);
        body.setLineWrap(true);
        body.setWrapStyleWord(true);
        body.setEditable(false);
        body.setFocusable(false);
        body.setOpaque(false);
        body.setBorder(null);
        body.setFont(Theme.font(Font.PLAIN, 13));
        body.setForeground(Theme.TEXT_2);
        body.setSize(330, 1000);
        text.add(body, BorderLayout.CENTER);
        header.add(text, BorderLayout.CENTER);
        root.add(header, BorderLayout.CENTER);

        ModernButton cancel = new ModernButton("Cancel", null, ModernButton.Style.SECONDARY);
        ModernButton ok = new ModernButton(confirmText, null,
                danger ? ModernButton.Style.DANGER : ModernButton.Style.PRIMARY);
        cancel.addActionListener(e -> dialog.dispose());
        ok.addActionListener(e -> {
            result[0] = true;
            dialog.dispose();
        });
        JPanel buttons = UiKit.transparent(new BorderLayout());
        buttons.add(UiKit.hbox(10, cancel, ok), BorderLayout.EAST);
        root.add(buttons, BorderLayout.SOUTH);

        dialog.setContentPane(root);
        dialog.getRootPane().setDefaultButton(ok);
        dialog.getRootPane().registerKeyboardAction(e -> dialog.dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
        dialog.pack();
        dialog.setLocationRelativeTo(owner);
        SwingUtilities.invokeLater(ok::requestFocusInWindow);
        dialog.setVisible(true); // blocks until the dialog is closed
        return result[0];
    }
}
