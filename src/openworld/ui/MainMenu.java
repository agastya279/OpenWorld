package openworld.ui;

import openworld.Main;
import openworld.core.GameMode;
import openworld.core.SaveManager;
import openworld.core.Settings;
import openworld.core.World;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Random;

/** Title screen: create worlds in four modes and manage saved worlds. */
public final class MainMenu extends JPanel {
    private final GameWindow window;
    private final JTextField nameField = new JTextField("My World", 18);
    private final JTextField seedField = new JTextField("", 18);
    private final JLabel modeDesc = UITheme.label("", UITheme.SMALL, UITheme.MUTED);
    private final JPanel worldList = new JPanel();
    private final JToggleButton[] modeButtons = new JToggleButton[GameMode.values().length];
    private GameMode selectedMode = GameMode.SURVIVAL;

    public MainMenu(GameWindow window) {
        this.window = window;
        setBackground(UITheme.BG);
        setLayout(new BorderLayout(20, 16));
        setBorder(new javax.swing.border.EmptyBorder(24, 32, 18, 32));

        add(buildHeader(), BorderLayout.NORTH);
        JPanel content = new JPanel(new GridLayout(1, 2, 22, 0));
        content.setOpaque(false);
        content.add(buildCreatePanel());
        content.add(buildWorldsPanel());
        add(content, BorderLayout.CENTER);
        add(buildFooter(), BorderLayout.SOUTH);
        refresh();
    }

    private JPanel buildHeader() {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        JLabel title = UITheme.label("OpenWorld!", UITheme.TITLE, UITheme.ACCENT);
        title.setAlignmentX(LEFT_ALIGNMENT);
        JLabel sub = UITheme.label("A 2-D open-world sandbox RPG  •  v" + Main.VERSION,
                UITheme.NORMAL, UITheme.MUTED);
        sub.setAlignmentX(LEFT_ALIGNMENT);
        p.add(title);
        p.add(sub);
        return p;
    }

    private JPanel buildCreatePanel() {
        JPanel outer = UITheme.card();
        outer.setLayout(new BorderLayout(10, 12));
        outer.add(UITheme.label("Create a New World", UITheme.HEADING, UITheme.TEXT), BorderLayout.NORTH);

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.anchor = GridBagConstraints.WEST;
        c.insets = new Insets(4, 0, 4, 0);
        c.gridx = 0; c.gridy = 0;
        form.add(UITheme.label("World name", UITheme.SMALL, UITheme.MUTED), c);
        c.gridx = 1; c.weightx = 1; c.fill = GridBagConstraints.HORIZONTAL;
        form.add(nameField, c);
        c.gridx = 0; c.gridy = 1; c.weightx = 0; c.fill = GridBagConstraints.NONE;
        form.add(UITheme.label("Seed (optional)", UITheme.SMALL, UITheme.MUTED), c);
        c.gridx = 1; c.weightx = 1; c.fill = GridBagConstraints.HORIZONTAL;
        form.add(seedField, c);

        JPanel modes = new JPanel(new GridLayout(2, 2, 8, 8));
        modes.setOpaque(false);
        ButtonGroup group = new ButtonGroup();
        for (int i = 0; i < GameMode.values().length; i++) {
            GameMode m = GameMode.values()[i];
            JRadioButton rb = new JRadioButton(m.label);
            rb.setOpaque(false);
            rb.setForeground(new Color(m.color));
            rb.setFont(UITheme.NORMAL);
            rb.setFocusPainted(false);
            final int idx = i;
            rb.addActionListener(e -> {
                selectedMode = GameMode.values()[idx];
                modeDesc.setText(selectedMode.description);
                modeDesc.setForeground(new Color(selectedMode.color));
            });
            group.add(rb);
            modeButtons[i] = rb;
            modes.add(rb);
        }
        modeButtons[0].setSelected(true);
        modeDesc.setText(selectedMode.description);
        modeDesc.setForeground(new Color(selectedMode.color));

        JPanel bottom = new JPanel(new BorderLayout(8, 8));
        bottom.setOpaque(false);
        bottom.add(modeDesc, BorderLayout.CENTER);
        JButton create = UITheme.button("Create & Play");
        create.setBackground(UITheme.ACCENT);
        create.addActionListener(e -> createWorld());
        bottom.add(create, BorderLayout.EAST);

        outer.add(form, BorderLayout.CENTER);
        JPanel south = new JPanel(new BorderLayout(0, 10));
        south.setOpaque(false);
        south.add(modes, BorderLayout.NORTH);
        south.add(bottom, BorderLayout.SOUTH);
        outer.add(south, BorderLayout.SOUTH);
        return outer;
    }

    private void createWorld() {
        String name = nameField.getText().trim();
        if (name.isEmpty()) name = "New World";
        name = SaveManager.uniqueName(name);
        long seed;
        String seedText = seedField.getText().trim();
        if (seedText.isEmpty()) seed = new Random().nextLong();
        else {
            try { seed = Long.parseLong(seedText); }
            catch (NumberFormatException ex) {
                seed = seedText.hashCode();
            }
        }
        World world = new World(name, seed, selectedMode);
        try {
            SaveManager.save(world);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Could not save world: " + ex.getMessage(),
                    "OpenWorld!", JOptionPane.ERROR_MESSAGE);
        }
        window.startWorld(world);
    }

    private JPanel buildWorldsPanel() {
        JPanel outer = UITheme.card();
        outer.setLayout(new BorderLayout(10, 12));
        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        head.add(UITheme.label("Saved Worlds", UITheme.HEADING, UITheme.TEXT), BorderLayout.WEST);
        JButton refresh = UITheme.button("Refresh");
        refresh.addActionListener(e -> refresh());
        head.add(refresh, BorderLayout.EAST);
        outer.add(head, BorderLayout.NORTH);

        worldList.setLayout(new BoxLayout(worldList, BoxLayout.Y_AXIS));
        worldList.setOpaque(false);
        JScrollPane scroll = new JScrollPane(worldList);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(UITheme.PANEL);
        outer.add(scroll, BorderLayout.CENTER);
        return outer;
    }

    public void refresh() {
        worldList.removeAll();
        List<SaveManager.WorldInfo> infos = SaveManager.list();
        if (infos.isEmpty()) {
            worldList.add(UITheme.label("No worlds yet. Create one on the left!", UITheme.NORMAL, UITheme.MUTED));
        }
        for (SaveManager.WorldInfo info : infos) {
            worldList.add(worldRow(info));
            worldList.add(Box.createVerticalStrut(6));
        }
        worldList.revalidate();
        worldList.repaint();
    }

    private JPanel worldRow(SaveManager.WorldInfo info) {
        JPanel row = new JPanel(new BorderLayout(8, 4));
        row.setBackground(UITheme.PANEL_LIGHT);
        row.setBorder(new javax.swing.border.EmptyBorder(10, 12, 10, 12));
        row.setMaximumSize(new Dimension(1000, 76));
        GameMode mode = GameMode.valueOf(info.mode);
        String date = new SimpleDateFormat("MMM d, HH:mm").format(new Date(info.lastPlayed));
        String detail = String.format("%s  •  Day %d  •  Level %d  •  Seed %d  •  %s",
                mode.label, info.day, info.level, info.seed, date);
        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        JLabel title = UITheme.label(info.name + (info.gameOver ? "  [Hardcore: Fallen]" : ""),
                UITheme.NORMAL, new Color(mode.color));
        text.add(title);
        text.add(UITheme.label(detail, UITheme.SMALL, UITheme.MUTED));
        row.add(text, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        actions.setOpaque(false);
        if (info.gameOver) {
            JButton del = UITheme.button("Delete");
            del.addActionListener(e -> deleteWorld(info.name));
            actions.add(del);
        } else {
            JButton play = UITheme.button("Play");
            play.setBackground(UITheme.ACCENT);
            play.addActionListener(e -> loadWorld(info.name));
            JButton del = UITheme.button("Delete");
            del.addActionListener(e -> deleteWorld(info.name));
            actions.add(play);
            actions.add(del);
        }
        row.add(actions, BorderLayout.EAST);
        return row;
    }

    private void loadWorld(String name) {
        File f = SaveManager.fileFor(name);
        try {
            World w = SaveManager.load(f);
            window.startWorld(w);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Could not load '" + name + "': " + ex.getMessage(),
                    "OpenWorld!", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void deleteWorld(String name) {
        int ok = JOptionPane.showConfirmDialog(this, "Permanently delete '" + name + "'?",
                "Delete World", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (ok == JOptionPane.YES_OPTION) {
            SaveManager.delete(SaveManager.fileFor(name));
            refresh();
        }
    }

    private JPanel buildFooter() {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 14, 0));
        p.setOpaque(false);
        JToggleButton sound = new JToggleButton("Sound: " + (Settings.sound ? "On" : "Off"));
        JToggleButton mini = new JToggleButton("Minimap: " + (Settings.minimap ? "On" : "Off"));
        JToggleButton fps = new JToggleButton("FPS: " + (Settings.showFps ? "On" : "Off"));
        for (JToggleButton b : new JToggleButton[]{sound, mini, fps}) {
            b.setFont(UITheme.SMALL);
            b.setForeground(UITheme.TEXT);
            b.setBackground(UITheme.PANEL_LIGHT);
            b.setOpaque(true);
            b.setFocusPainted(false);
            b.setBorderPainted(false);
            p.add(b);
        }
        sound.addActionListener(e -> {
            Settings.sound = !Settings.sound;
            sound.setText("Sound: " + (Settings.sound ? "On" : "Off"));
            Settings.save();
        });
        mini.addActionListener(e -> {
            Settings.minimap = !Settings.minimap;
            mini.setText("Minimap: " + (Settings.minimap ? "On" : "Off"));
            Settings.save();
        });
        fps.addActionListener(e -> {
            Settings.showFps = !Settings.showFps;
            fps.setText("FPS: " + (Settings.showFps ? "On" : "Off"));
            Settings.save();
        });
        return p;
    }
}
