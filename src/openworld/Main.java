package openworld;

import openworld.core.Settings;
import openworld.ui.GameWindow;

import java.awt.GraphicsEnvironment;
import javax.swing.SwingUtilities;

/** Entry point for OpenWorld! — a top-down 2D open-world sandbox RPG. */
public final class Main {
    public static final String VERSION = "1.4.0-alpha";

    private Main() {}

    public static void main(String[] args) {
        Settings.load();
        if (GraphicsEnvironment.isHeadless()) {
            System.out.println("OpenWorld! " + VERSION + " requires a graphical display to play.");
            System.out.println("Run the headless logic test suite with: ./test.sh");
            return;
        }
        SwingUtilities.invokeLater(() -> {
            GameWindow window = new GameWindow();
            window.setVisible(true);
        });
    }
}
