package openworld.ui;

import openworld.core.World;

import javax.swing.JFrame;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Dimension;

/** Top-level window that switches between the main menu, gameplay and modal screens. */
public final class GameWindow extends JFrame {
    private final MainMenu menu;
    private GamePanel gamePanel;
    private World currentWorld;

    public GameWindow() {
        super("OpenWorld!");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        if (Assets.icon() != null) setIconImage(Assets.icon());
        setMinimumSize(new Dimension(960, 640));
        setSize(1280, 780);
        setLocationRelativeTo(null);
        menu = new MainMenu(this);
        setContentPane(menu);
    }

    public void showMenu() {
        if (gamePanel != null) {
            gamePanel.stop();
            gamePanel = null;
            currentWorld = null;
        }
        menu.refresh();
        setContentPane(menu);
        revalidate();
        repaint();
    }

    public void startWorld(World world) {
        if (gamePanel != null) gamePanel.stop();
        currentWorld = world;
        gamePanel = new GamePanel(this, world);
        setContentPane(gamePanel);
        revalidate();
        repaint();
        gamePanel.start();
        gamePanel.requestFocusInWindow();
    }

    public void showOverlay(JPanel screen) {
        if (gamePanel != null) gamePanel.setPaused(true);
        setContentPane(screen);
        screen.setFocusable(true);
        revalidate();
        repaint();
        screen.requestFocusInWindow();
    }

    public void resumeGame() {
        if (gamePanel == null) { showMenu(); return; }
        setContentPane(gamePanel);
        revalidate();
        repaint();
        gamePanel.setPaused(false);
        gamePanel.requestFocusInWindow();
        gamePanel.start();
    }

    public GamePanel gamePanel() { return gamePanel; }
    public World currentWorld() { return currentWorld; }
    public MainMenu menu() { return menu; }

    public void quitToMenu() {
        if (gamePanel != null) gamePanel.saveWorld();
        showMenu();
    }

    @Override
    public void dispose() {
        if (gamePanel != null) gamePanel.stop();
        super.dispose();
    }
}
