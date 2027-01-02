package openworld.ui;

import openworld.Main;
import openworld.core.GameMode;
import openworld.core.SaveManager;
import openworld.core.Settings;
import openworld.core.Tiles;
import openworld.core.World;
import openworld.render.Renderer;
import openworld.render.RenderState;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.RadialGradientPaint;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Random;

/** Polished title screen with a live top-down world backdrop, mode cards and world manager. */
public final class MainMenu extends JPanel {
    private static final String[] MODE_TAGLINES = {
        "Mine • Craft • Survive the night",
        "Unlimited blocks • Instant build • Fly",
        "No monsters • Gentle regeneration",
        "One life • Permanent death"
    };

    private final GameWindow window;
    private final JTextField nameField = new JTextField("My World", 18);
    private final JTextField seedField = new JTextField("", 18);
    private final JLabel modeDesc = UITheme.label("", UITheme.SMALL, UITheme.MUTED);
    private final JPanel worldList = new JPanel();
    private final JToggleButton[] modeButtons = new JToggleButton[GameMode.values().length];
    private GameMode selectedMode = GameMode.SURVIVAL;
    private BufferedImage backdrop;

    public MainMenu(GameWindow window) {
        this.window = window;
        setOpaque(false);
        setBorder(new javax.swing.border.EmptyBorder(22, 32, 16, 32));
        setLayout(new BorderLayout(16, 14));
        backdrop = makeBackdrop();

        add(buildHeader(), BorderLayout.NORTH);
        JPanel content = new JPanel(new GridLayout(1, 2, 22, 0));
        content.setOpaque(false);
        content.add(buildCreatePanel());
        content.add(buildWorldsPanel());
        add(content, BorderLayout.CENTER);
        add(buildFooter(), BorderLayout.SOUTH);
        refresh();
    }

    /** Renders one scenic overhead snapshot of a generated world behind the menu. */
    private BufferedImage makeBackdrop() {
        try {
            World preview = new World("preview", 20261231, GameMode.CREATIVE);
            preview.time = 0.20;
            int bx = 0, by = 0, best = -1000;
            for (int y = -32; y <= 32; y += 4) {
                for (int x = -32; x <= 32; x += 4) {
                    int score = 0;
                    for (int dy = -7; dy <= 7; dy++) {
                        for (int dx = -10; dx <= 10; dx++) {
                            int t = preview.getTile(x + dx, y + dy);
                            if (t == Tiles.WOOD || t == Tiles.LEAVES) score += 2;
                            else if (t == Tiles.WATER) score += 1;
                            else if (t == Tiles.GRASS) score += 1;
                            else if (t == Tiles.FLOWER) score += 3;
                        }
                    }
                    if (score > best) { best = score; bx = x; by = y; }
                }
            }
            int w = 960, h = 600;
            BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = img.createGraphics();
            RenderState st = new RenderState();
            st.camX = bx - w / (2.0 * Renderer.TILE_PX);
            st.camY = by - h / (2.0 * Renderer.TILE_PX);
            st.hoverX = Integer.MIN_VALUE;
            new Renderer().render(g, w, h, preview, st);
            g.dispose();
            return img;
        } catch (Exception ignored) {
            return null;
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        int w = getWidth(), h = getHeight();
        if (backdrop != null && w > 0 && h > 0) {
            g2.drawImage(backdrop, 0, 0, w, h, null);
            g2.setPaint(new GradientPaint(0, 0, new Color(8, 15, 23, 185),
                    0, h, new Color(7, 12, 20, 230)));
            g2.fillRect(0, 0, w, h);
            g2.setPaint(new RadialGradientPaint(new Point2D.Float(w * 0.18f, h * 0.14f),
                    Math.max(200, w * 0.42f), new float[]{0f, 1f},
                    new Color[]{new Color(92, 214, 139, 48), new Color(92, 214, 139, 0)}));
            g2.fillRect(0, 0, w, h);
            g2.setColor(UITheme.argb(0x5CD68B, 110));
            g2.fillRect(0, 0, w, 3);
        } else {
            g2.setColor(UITheme.BG);
            g2.fillRect(0, 0, w, h);
        }
        g2.dispose();
        super.paintComponent(g);
    }

    private JPanel buildHeader() {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BorderLayout(20, 6));

        BufferedImage banner = Assets.banner();
        if (banner != null) {
            JPanel art = new BannerPanel(banner);
            p.add(art, BorderLayout.WEST);
        }

        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        JLabel badge = UITheme.label("TOP-DOWN OPEN-WORLD RPG", UITheme.BADGE, UITheme.ACCENT);
        badge.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(92, 214, 139, 140), 1),
                new javax.swing.border.EmptyBorder(4, 9, 4, 9)));
        badge.setAlignmentX(LEFT_ALIGNMENT);
        text.add(badge);
        text.add(Box.createVerticalStrut(6));
        if (banner == null) {
            JLabel title = UITheme.label("OpenWorld!", UITheme.TITLE, UITheme.TEXT);
            title.setAlignmentX(LEFT_ALIGNMENT);
            text.add(title);
        }
        JLabel sub = UITheme.label(
                "Explore infinite biomes, mine ore, craft gear, build a home and outlast the night  •  v" + Main.VERSION,
                UITheme.NORMAL, UITheme.MUTED);
        sub.setAlignmentX(LEFT_ALIGNMENT);
        text.add(sub);
        p.add(text, BorderLayout.CENTER);
        return p;
    }

    /** Displays the packaged 1200x300 title banner scaled smoothly into the header. */
    private static final class BannerPanel extends JPanel {
        private final BufferedImage banner;
        private static final int W = 520, H = 130;

        BannerPanel(BufferedImage banner) { this.banner = banner; }

        @Override public Dimension getPreferredSize() { return new Dimension(W, H); }
        @Override public Dimension getMinimumSize() { return getPreferredSize(); }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION,
                    java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g2.drawImage(banner, 0, 0, W, H, null);
            g2.dispose();
        }
    }

    private JPanel buildCreatePanel() {
        JPanel outer = UITheme.card();
        outer.setLayout(new BorderLayout(10, 12));
        outer.add(UITheme.label("Create a New World", UITheme.HEADING, UITheme.TEXT), BorderLayout.NORTH);

        JPanel form = new JPanel(new GridLayout(2, 2, 10, 8));
        form.setOpaque(false);
        form.add(UITheme.label("World name", UITheme.SMALL, UITheme.MUTED));
        form.add(UITheme.label("Seed (optional)", UITheme.SMALL, UITheme.MUTED));
        styleField(nameField);
        styleField(seedField);
        form.add(nameField);
        form.add(seedField);
        outer.add(form, BorderLayout.CENTER);

        JPanel south = new JPanel(new BorderLayout(0, 10));
        south.setOpaque(false);
        JPanel modes = new JPanel(new GridLayout(2, 2, 8, 8));
        modes.setOpaque(false);
        ButtonGroup group = new ButtonGroup();
        for (int i = 0; i < GameMode.values().length; i++) {
            GameMode m = GameMode.values()[i];
            JToggleButton rb = new JToggleButton();
            rb.setHorizontalAlignment(SwingConstants.LEFT);
            rb.setFont(UITheme.NORMAL);
            rb.setFocusPainted(false);
            rb.setBorderPainted(false);
            rb.setOpaque(true);
            rb.setMargin(new Insets(8, 11, 8, 11));
            String hex = String.format("%06X", m.color);
            rb.setText("<html><b style='color:#" + hex + ";font-size:14px'>" + m.label
                    + "</b><br><font color='#9FB3C6' size='2'>" + MODE_TAGLINES[i] + "</font></html>");
            final int idx = i;
            rb.addActionListener(e -> {
                selectedMode = GameMode.values()[idx];
                modeDesc.setText(selectedMode.description);
                modeDesc.setForeground(new Color(selectedMode.color));
            });
            styleModeButton(rb, m.color, i == 0);
            group.add(rb);
            modeButtons[i] = rb;
            modes.add(rb);
        }
        south.add(modes, BorderLayout.NORTH);
        modeDesc.setText(selectedMode.description);
        modeDesc.setForeground(new Color(selectedMode.color));

        JPanel bottom = new JPanel(new BorderLayout(10, 8));
        bottom.setOpaque(false);
        bottom.add(modeDesc, BorderLayout.CENTER);
        JButton create = UITheme.button("Create & Play  →");
        create.setBackground(UITheme.ACCENT);
        create.setForeground(new Color(0x0B1A12));
        create.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 15));
        create.addActionListener(e -> createWorld());
        bottom.add(create, BorderLayout.EAST);
        south.add(bottom, BorderLayout.SOUTH);
        outer.add(south, BorderLayout.SOUTH);
        return outer;
    }

    private void styleField(JTextField f) {
        f.setFont(UITheme.NORMAL);
        f.setForeground(UITheme.TEXT);
        f.setBackground(new Color(0x0E1925));
        f.setCaretColor(UITheme.ACCENT);
        f.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0x3B5570), 1),
                new javax.swing.border.EmptyBorder(6, 9, 6, 9)));
    }

    private void styleModeButton(JToggleButton b, int color, boolean selected) {
        b.setBackground(selected ? new Color(0x274357) : new Color(0x1A2A3A));
        b.addChangeListener(e -> {
            boolean active = b.isSelected();
            boolean hover = b.getModel().isRollover();
            b.setBackground(active ? new Color(0x274357)
                    : hover ? new Color(0x22374B) : new Color(0x1A2A3A));
            b.setBorder(active ? BorderFactory.createLineBorder(new Color(color), 2)
                    : BorderFactory.createLineBorder(new Color(0x2C4258), 1));
        });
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
            catch (NumberFormatException ex) { seed = seedText.hashCode(); }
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
        scroll.getViewport().setOpaque(false);
        scroll.setOpaque(false);
        outer.add(scroll, BorderLayout.CENTER);
        return outer;
    }

    public void refresh() {
        worldList.removeAll();
        List<SaveManager.WorldInfo> infos = SaveManager.list();
        if (infos.isEmpty()) {
            JPanel empty = new JPanel();
            empty.setOpaque(false);
            empty.setLayout(new BoxLayout(empty, BoxLayout.Y_AXIS));
            empty.add(Box.createVerticalStrut(28));
            JLabel icon = UITheme.label("✦", new Font(Font.SANS_SERIF, Font.PLAIN, 40), UITheme.ACCENT);
            icon.setAlignmentX(CENTER_ALIGNMENT);
            empty.add(icon);
            empty.add(Box.createVerticalStrut(8));
            JLabel hint = UITheme.label("No worlds yet — create one on the left!", UITheme.NORMAL, UITheme.MUTED);
            hint.setAlignmentX(CENTER_ALIGNMENT);
            empty.add(hint);
            worldList.add(empty);
        }
        for (SaveManager.WorldInfo info : infos) {
            worldList.add(worldRow(info));
            worldList.add(Box.createVerticalStrut(7));
        }
        worldList.revalidate();
        worldList.repaint();
    }

    private JPanel worldRow(SaveManager.WorldInfo info) {
        JPanel row = new JPanel(new BorderLayout(8, 4));
        row.setBackground(new Color(0x1D2E40));
        row.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0x35506A), 1),
                new javax.swing.border.EmptyBorder(10, 12, 10, 12)));
        row.setMaximumSize(new Dimension(1000, 78));
        GameMode mode = GameMode.valueOf(info.mode);
        String date = new SimpleDateFormat("MMM d, HH:mm").format(new Date(info.lastPlayed));
        String detail = String.format("%s  •  Day %d  •  Lv %d  •  Seed %d  •  %s",
                mode.label, info.day, info.level, info.seed, date);
        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        text.add(UITheme.label(info.name + (info.gameOver ? "   [Fallen]" : ""),
                UITheme.HEADING, new Color(mode.color)));
        text.add(UITheme.label(detail, UITheme.SMALL, UITheme.MUTED));
        row.add(text, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        actions.setOpaque(false);
        if (info.gameOver) {
            JButton del = UITheme.button("Delete");
            del.addActionListener(e -> deleteWorld(info.name));
            actions.add(del);
        } else {
            JButton play = UITheme.button("Play  →");
            play.setBackground(UITheme.ACCENT);
            play.setForeground(new Color(0x0B1A12));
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
        JPanel p = new JPanel(new BorderLayout(10, 0));
        p.setOpaque(false);
        JPanel settings = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        settings.setOpaque(false);
        JToggleButton sound = new JToggleButton("♪  Sound: " + (Settings.sound ? "On" : "Off"));
        JToggleButton mini = new JToggleButton("▦  Minimap: " + (Settings.minimap ? "On" : "Off"));
        JToggleButton fps = new JToggleButton("◷  FPS: " + (Settings.showFps ? "On" : "Off"));
        for (JToggleButton b : new JToggleButton[]{sound, mini, fps}) {
            b.setFont(UITheme.SMALL);
            b.setForeground(UITheme.TEXT);
            b.setBackground(new Color(0x1B2B3B));
            b.setOpaque(true);
            b.setFocusPainted(false);
            b.setBorderPainted(false);
            b.setSelected(true);
            b.setMargin(new Insets(5, 10, 5, 10));
            settings.add(b);
        }
        sound.addActionListener(e -> {
            Settings.sound = !Settings.sound;
            sound.setText("♪  Sound: " + (Settings.sound ? "On" : "Off"));
            Settings.save();
        });
        mini.addActionListener(e -> {
            Settings.minimap = !Settings.minimap;
            mini.setText("▦  Minimap: " + (Settings.minimap ? "On" : "Off"));
            Settings.save();
        });
        fps.addActionListener(e -> {
            Settings.showFps = !Settings.showFps;
            fps.setText("◷  FPS: " + (Settings.showFps ? "On" : "Off"));
            Settings.save();
        });
        p.add(settings, BorderLayout.WEST);
        p.add(UITheme.label("WASD to explore  •  Left-click to mine  •  Right-click to build",
                UITheme.SMALL, UITheme.MUTED), BorderLayout.EAST);
        return p;
    }
}
