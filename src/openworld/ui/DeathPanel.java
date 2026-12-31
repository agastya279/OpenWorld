package openworld.ui;

import openworld.core.World;

import javax.swing.JButton;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;

/** Respawn screen for normal modes, permanent game-over screen for hardcore worlds. */
public final class DeathPanel extends JPanel {
    public DeathPanel(GameWindow window, World world, boolean hardcore) {
        setBackground(UITheme.argb(hardcore ? 0x220B0B : 0x100D13, 235));
        setOpaque(true);
        setBorder(new javax.swing.border.EmptyBorder(50, 60, 50, 60));
        setLayout(new BorderLayout(16, 16));

        JPanel center = new JPanel();
        center.setOpaque(false);
        center.setLayout(new javax.swing.BoxLayout(center, javax.swing.BoxLayout.Y_AXIS));
        center.setAlignmentX(CENTER_ALIGNMENT);

        String title = hardcore ? "GAME OVER" : "YOU DIED";
        String subtitle = hardcore
                ? "Hardcore mode: one life only. '" + world.name + "' has been deleted."
                : "Defeated by " + world.deathReason + ". Your inventory is safe — respawn to keep exploring.";
        center.add(UITheme.label(title, new Font(Font.SANS_SERIF, Font.BOLD, 48),
                new Color(hardcore ? 0xFF4444 : 0xFF6666)));
        center.add(javax.swing.Box.createVerticalStrut(10));
        center.add(UITheme.label(subtitle, UITheme.NORMAL, UITheme.TEXT));
        center.add(javax.swing.Box.createVerticalStrut(18));

        String stats = String.format("Day %d  •  Level %d  •  %d mobs defeated  •  %d blocks mined  •  %d placed  •  Seed %d",
                world.day, world.player.level, world.player.mobsKilled,
                world.player.blocksMined, world.player.blocksPlaced, world.seed);
        center.add(UITheme.label(stats, UITheme.SMALL, UITheme.MUTED));
        center.add(javax.swing.Box.createVerticalStrut(24));

        if (!hardcore) {
            JButton respawn = UITheme.button("Respawn");
            respawn.setBackground(UITheme.ACCENT);
            respawn.setAlignmentX(CENTER_ALIGNMENT);
            respawn.addActionListener(e -> window.gamePanel().respawn());
            center.add(respawn);
            center.add(javax.swing.Box.createVerticalStrut(8));
        }
        JButton menu = UITheme.button("Main Menu");
        menu.setAlignmentX(CENTER_ALIGNMENT);
        menu.addActionListener(e -> {
            if (!hardcore) {
                world.respawnPlayer();
                window.quitToMenu();
            } else window.showMenu();
        });
        center.add(menu);
        add(center, BorderLayout.CENTER);

        addKeyListener(new KeyAdapter() {
            @Override public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ENTER && !hardcore) window.gamePanel().respawn();
                else if (e.getKeyCode() == KeyEvent.VK_ESCAPE) {
                    if (!hardcore) window.gamePanel().respawn();
                }
            }
        });
    }
}
