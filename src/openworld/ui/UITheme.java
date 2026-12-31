package openworld.ui;

import javax.swing.AbstractButton;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import java.awt.Color;
import java.awt.Font;
import java.awt.Insets;

/** Shared look-and-feel helpers for OpenWorld! menus. */
public final class UITheme {
    public static final Color BG = new Color(0x0D151E);
    public static final Color PANEL = new Color(0x162331);
    public static final Color PANEL_LIGHT = new Color(0x213246);
    public static final Color BORDER = new Color(0x3B5570);
    public static final Color TEXT = new Color(0xF0F5F9);
    public static final Color MUTED = new Color(0x9FB3C6);
    public static final Color ACCENT = new Color(0x5CD68B);
    public static final Color GOLD = new Color(0xF4C95B);
    public static final Font TITLE = new Font(Font.SANS_SERIF, Font.BOLD, 56);
    public static final Font HEADING = new Font(Font.SANS_SERIF, Font.BOLD, 22);
    public static final Font NORMAL = new Font(Font.SANS_SERIF, Font.PLAIN, 14);
    public static final Font SMALL = new Font(Font.SANS_SERIF, Font.PLAIN, 12);
    public static final Font BADGE = new Font(Font.SANS_SERIF, Font.BOLD, 11);

    private UITheme() {}

    public static JPanel card() {
        JPanel p = new JPanel();
        p.setBackground(PANEL);
        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0x3A566E, 160), 1),
                new EmptyBorder(16, 18, 16, 18)));
        return p;
    }

    public static JButton button(String text) {
        JButton b = new JButton(text);
        style(b);
        return b;
    }

    public static void style(AbstractButton b) {
        b.setFont(NORMAL);
        b.setForeground(TEXT);
        b.setBackground(PANEL_LIGHT);
        b.setFocusPainted(false);
        b.setOpaque(true);
        b.setBorderPainted(false);
        b.setMargin(new Insets(9, 15, 9, 15));
        b.addChangeListener(e -> {
            if (b.isEnabled()) b.setBackground(b.getModel().isRollover() ? new Color(0x304960) : PANEL_LIGHT);
        });
    }

    public static Color argb(int rgb, int alpha) {
        return new Color((rgb >> 16) & 255, (rgb >> 8) & 255, rgb & 255, alpha);
    }

    public static JLabel label(String text, Font font, Color color) {
        JLabel l = new JLabel(text);
        l.setFont(font);
        l.setForeground(color);
        return l;
    }
}
