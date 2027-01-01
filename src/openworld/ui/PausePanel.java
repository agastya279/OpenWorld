package openworld.ui;

import openworld.core.SaveManager;
import openworld.core.Settings;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JToggleButton;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;

/** Pause menu with settings, controls reference and save/quit actions. */
public final class PausePanel extends JPanel {
    public PausePanel(GameWindow window) {
        setBackground(UITheme.argb(0x0C1118, 225));
        setOpaque(true);
        setBorder(new javax.swing.border.EmptyBorder(40, 60, 40, 60));
        setLayout(new BorderLayout(20, 16));

        JPanel center = new JPanel();
        center.setOpaque(false);
        center.setLayout(new BoxLayout(center, BoxLayout.Y_AXIS));
        center.setAlignmentX(CENTER_ALIGNMENT);
        center.add(UITheme.label("Paused", new java.awt.Font(java.awt.Font.SANS_SERIF, java.awt.Font.BOLD, 38),
                UITheme.ACCENT));
        center.add(javax.swing.Box.createVerticalStrut(14));

        JButton resume = UITheme.button("Resume Game");
        resume.setBackground(UITheme.ACCENT);
        resume.setAlignmentX(CENTER_ALIGNMENT);
        resume.addActionListener(e -> window.resumeGame());
        center.add(resume);
        center.add(javax.swing.Box.createVerticalStrut(8));

        JButton save = UITheme.button("Save World Now");
        save.setAlignmentX(CENTER_ALIGNMENT);
        save.addActionListener(e -> {
            try {
                SaveManager.save(window.currentWorld());
                JOptionPane.inform(this, "World saved!");
            } catch (Exception ex) {
                JOptionPane.error(this, "Save failed: " + ex.getMessage());
            }
        });
        center.add(save);
        center.add(javax.swing.Box.createVerticalStrut(8));

        JButton menu = UITheme.button("Save & Quit to Main Menu");
        menu.setAlignmentX(CENTER_ALIGNMENT);
        menu.addActionListener(e -> window.quitToMenu());
        center.add(menu);

        add(center, BorderLayout.CENTER);

        JPanel bottom = new JPanel();
        bottom.setOpaque(false);
        bottom.setLayout(new BoxLayout(bottom, BoxLayout.Y_AXIS));
        bottom.add(settingsRow());
        bottom.add(javax.swing.Box.createVerticalStrut(10));
        bottom.add(controlsCard());
        add(bottom, BorderLayout.SOUTH);

        addKeyListener(new KeyAdapter() {
            @Override public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ESCAPE) window.resumeGame();
            }
        });
    }

    private JPanel settingsRow() {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 0));
        p.setOpaque(false);
        JToggleButton sound = toggle("Sound", Settings.sound);
        sound.addActionListener(e -> { Settings.sound = !Settings.sound; sound.setText("Sound: " + onOff(Settings.sound)); Settings.save(); });
        JToggleButton mini = toggle("Minimap", Settings.minimap);
        mini.addActionListener(e -> { Settings.minimap = !Settings.minimap; mini.setText("Minimap: " + onOff(Settings.minimap)); Settings.save(); });
        JToggleButton fps = toggle("FPS", Settings.showFps);
        fps.addActionListener(e -> { Settings.showFps = !Settings.showFps; fps.setText("FPS: " + onOff(Settings.showFps)); Settings.save(); });

        JPanel vol = new JPanel(new FlowLayout(FlowLayout.CENTER, 6, 0));
        vol.setOpaque(false);
        JLabel volLabel = UITheme.label("Volume: " + Settings.clampVolume(Settings.volume) + "%", UITheme.SMALL, UITheme.TEXT);
        JButton down = UITheme.button("-");
        JButton up = UITheme.button("+");
        down.addActionListener(e -> {
            Settings.volume = Settings.clampVolume(Settings.volume - 10);
            if (Settings.volume > 0) Settings.sound = true;
            volLabel.setText("Volume: " + Settings.volume + "%");
            Settings.save();
        });
        up.addActionListener(e -> {
            Settings.volume = Settings.clampVolume(Settings.volume + 10);
            if (Settings.volume > 0) Settings.sound = true;
            volLabel.setText("Volume: " + Settings.volume + "%");
            Settings.save();
        });
        vol.add(down);
        vol.add(volLabel);
        vol.add(up);

        p.add(sound); p.add(vol); p.add(mini); p.add(fps);
        return p;
    }

    private JToggleButton toggle(String name, boolean value) {
        JToggleButton b = new JToggleButton(name + ": " + onOff(value), value);
        b.setFont(UITheme.SMALL);
        b.setForeground(UITheme.TEXT);
        b.setBackground(UITheme.PANEL_LIGHT);
        b.setOpaque(true);
        b.setFocusPainted(false);
        b.setBorderPainted(false);
        return b;
    }

    private String onOff(boolean v) { return v ? "On" : "Off"; }

    private JPanel controlsCard() {
        JPanel card = UITheme.card();
        card.setBorder(BorderFactory.createEmptyBorder(10, 18, 10, 18));
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.add(UITheme.label("Controls", UITheme.SMALL, UITheme.GOLD));
        card.add(UITheme.label("WASD / Arrows: Move (top-down)    Shift: Sprint    Mouse: Aim",
                UITheme.SMALL, UITheme.TEXT));
        card.add(UITheme.label("Left Click: Mine / Attack    Right Click: Place / Use / Eat / Shoot",
                UITheme.SMALL, UITheme.TEXT));
        card.add(UITheme.label("1-9 or Scroll: Hotbar    E: Inventory & Crafting    C: Quests    Q: Drop",
                UITheme.SMALL, UITheme.TEXT));
        card.add(UITheme.label("F or double-tap Space: Fly (Creative)    B / N: Waypoints / Compass    F5: Quick save",
                UITheme.SMALL, UITheme.TEXT));
        card.add(UITheme.label("T: Commands (/help, /weather, /wp)    F3: FPS    Esc: Pause",
                UITheme.SMALL, UITheme.TEXT));
        return card;
    }

    private static final class JOptionPane {
        static void inform(java.awt.Component parent, String msg) {
            javax.swing.JOptionPane.showMessageDialog(parent, msg, "OpenWorld!",
                    javax.swing.JOptionPane.INFORMATION_MESSAGE);
        }
        static void error(java.awt.Component parent, String msg) {
            javax.swing.JOptionPane.showMessageDialog(parent, msg, "OpenWorld!",
                    javax.swing.JOptionPane.ERROR_MESSAGE);
        }
    }
}
