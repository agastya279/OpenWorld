package openworld.core;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.Properties;

/** Persistent user preferences. */
public final class Settings {
    public static boolean sound = true;
    public static int volume = 80; // 0..100 master volume for sound effects
    public static boolean minimap = true;
    public static boolean showFps = false;
    public static int viewDistance = 3;

    private static final File FILE = new File(System.getProperty("user.home"), ".openworld/settings.properties");

    private Settings() {}

    public static void load() {
        if (!FILE.exists()) return;
        try (FileInputStream in = new FileInputStream(FILE)) {
            Properties p = new Properties();
            p.load(in);
            sound = Boolean.parseBoolean(p.getProperty("sound", "true"));
            volume = clampVolume(Integer.parseInt(p.getProperty("volume", "80")));
            minimap = Boolean.parseBoolean(p.getProperty("minimap", "true"));
            showFps = Boolean.parseBoolean(p.getProperty("showFps", "false"));
            viewDistance = Math.max(2, Math.min(5, Integer.parseInt(p.getProperty("viewDistance", "3"))));
        } catch (Exception ignored) {}
    }

    public static void save() {
        try {
            FILE.getParentFile().mkdirs();
            Properties p = new Properties();
            p.setProperty("sound", String.valueOf(sound));
            p.setProperty("volume", String.valueOf(clampVolume(volume)));
            p.setProperty("minimap", String.valueOf(minimap));
            p.setProperty("showFps", String.valueOf(showFps));
            p.setProperty("viewDistance", String.valueOf(viewDistance));
            File tmp = new File(FILE.getPath() + ".tmp");
            try (FileOutputStream out = new FileOutputStream(tmp)) {
                p.store(out, "OpenWorld! settings");
            }
            try {
                Files.move(tmp.toPath(), FILE.toPath(),
                        StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (Exception atomicFailed) {
                Files.move(tmp.toPath(), FILE.toPath(), StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (Exception ignored) {}
    }

    public static int clampVolume(int v) {
        return Math.max(0, Math.min(100, v));
    }
}
