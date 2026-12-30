package openworld.ui;

import openworld.audio.SoundEngine;
import openworld.core.Quest;
import openworld.core.World;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;

/** RPG journal showing quest progress and claimable rewards. */
public final class QuestScreen extends JPanel {
    private final GameWindow window;
    private final World world;
    private final JPanel list = new JPanel();
    private final JLabel summary = UITheme.label("", UITheme.NORMAL, UITheme.GOLD);

    public QuestScreen(GameWindow window, World world) {
        this.window = window;
        this.world = world;
        setBackground(UITheme.BG);
        setBorder(new javax.swing.border.EmptyBorder(24, 32, 20, 32));
        setLayout(new BorderLayout(12, 12));

        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        head.add(UITheme.label("Adventurer's Journal", UITheme.HEADING, UITheme.GOLD), BorderLayout.WEST);
        JButton back = UITheme.button("Back (Esc)");
        back.addActionListener(e -> window.resumeGame());
        head.add(back, BorderLayout.EAST);
        add(head, BorderLayout.NORTH);

        list.setLayout(new javax.swing.BoxLayout(list, javax.swing.BoxLayout.Y_AXIS));
        list.setOpaque(false);
        JScrollPane scroll = new JScrollPane(list);
        scroll.getViewport().setBackground(UITheme.BG);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        add(scroll, BorderLayout.CENTER);

        summary.setHorizontalAlignment(JLabel.CENTER);
        add(summary, BorderLayout.SOUTH);

        addKeyListener(new KeyAdapter() {
            @Override public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ESCAPE || e.getKeyCode() == KeyEvent.VK_C) window.resumeGame();
            }
        });
        refresh();
    }

    private void refresh() {
        list.removeAll();
        summary.setText("Completed " + world.quests.completedCount() + " / " + world.quests.quests.size()
                + " quests   •   Level " + world.player.level + "   •   " + world.player.mobsKilled + " mobs defeated");
        for (Quest q : world.quests.quests) {
            list.add(questRow(q));
            list.add(javax.swing.Box.createVerticalStrut(8));
        }
        list.revalidate();
        list.repaint();
    }

    private JPanel questRow(Quest q) {
        JPanel row = UITheme.card();
        row.setLayout(new BorderLayout(12, 8));
        row.setMaximumSize(new Dimension(950, 92));
        Color col = q.claimed ? UITheme.MUTED : (q.isComplete() ? UITheme.GOLD : UITheme.TEXT);
        row.add(UITheme.label((q.claimed ? "✓ " : q.isComplete() ? "★ " : "◇ ") + q.title + "  —  " + q.description,
                UITheme.NORMAL, col), BorderLayout.NORTH);

        JPanel barWrap = new JPanel(new BorderLayout(8, 0));
        barWrap.setOpaque(false);
        JPanel barBg = new JPanel() {
            @Override protected void paintComponent(java.awt.Graphics g) {
                g.setColor(new Color(0x11161E));
                g.fillRect(0, 0, getWidth(), getHeight());
                g.setColor(q.isComplete() ? UITheme.GOLD : UITheme.ACCENT);
                g.fillRect(0, 0, (int) (getWidth() * q.fraction()), getHeight());
            }
        };
        barBg.setPreferredSize(new Dimension(300, 14));
        barWrap.add(barBg, BorderLayout.WEST);
        barWrap.add(UITheme.label(q.progress + " / " + q.target + "    Reward: " + q.rewardText(),
                UITheme.SMALL, UITheme.MUTED), BorderLayout.CENTER);
        row.add(barWrap, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        actions.setOpaque(false);
        if (q.claimed) actions.add(UITheme.label("Claimed", UITheme.SMALL, UITheme.MUTED));
        else {
            JButton claim = UITheme.button(q.isComplete() ? "Claim Reward" : "In Progress");
            claim.setEnabled(q.isComplete());
            if (q.isComplete()) claim.setBackground(UITheme.GOLD);
            claim.addActionListener(e -> {
                if (world.quests.claim(q, world)) {
                    SoundEngine.play("levelup");
                    refresh();
                }
            });
            actions.add(claim);
        }
        row.add(actions, BorderLayout.EAST);
        return row;
    }
}
