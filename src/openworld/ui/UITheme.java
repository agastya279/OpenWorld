package openworld.ui;

import javax.swing.AbstractButton;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import java.awt.Color;
import java.awt.Font;
import java.awt.Insets;

/** Shared look-and-feel helpers for OpenWorld! menus. */
public final class UITheme {
    public static final Color BG = new Color(0x121821);
    public static final Color PANEL = new Color(0x1E2733);
    public static final Color PANEL_LIGHT = new Color(0x283544);
    public static final Color BORDER = new Color(0x3B4A5D);
    public static final Color TEXT = new Color(0xE9EEF3);
    public static final Color MUTED = new Color(0x9DAAB8);
    public static final Color ACCENT = new Color(0x64C96B);
    public static final Color GOLD = new Color(0xF2C94C);
    public static final Font TITLE = new Font(Font.SANS_SERIF, Font.BOLD, 54);
    public static final Font HEADING = new Font(Font.SANS_SERIF, Font.BOLD, 22);
    public static final Font NORMAL = new Font(Font.SANS_SERIF, Font.PLAIN, 14);
    public static final Font SMALL = new Font(Font.SANS_SERIF, Font.PLAIN, 12);

    private UITheme() {}

    public static JPanel card() {
        JPanel p = new JPanel();
        p.setBackground(PANEL);
        p.setBorder(new EmptyBorder(14, 16, 14, 16));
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
        b.setMargin(new Insets(8, 14, 8, 14));
        b.addChangeListener(e -> {
            if (b.isEnabled()) b.setBackground(b.getModel().isRollover() ? new Color(0x374A5E) : PANEL_LIGHT);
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
