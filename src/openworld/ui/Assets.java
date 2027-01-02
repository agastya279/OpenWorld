package openworld.ui;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;

/** Loads the packaged game artwork (title banner, emblem icon and Windows .ico). */
public final class Assets {
    private static BufferedImage banner, icon;
    private static boolean loaded;

    private Assets() {}

    private static synchronized void load() {
        if (loaded) return;
        loaded = true;
        banner = read("banner.png");
        icon = read("icon-256.png");
    }

    private static BufferedImage read(String name) {
        try (InputStream in = Assets.class.getResourceAsStream("/assets/" + name)) {
            return in == null ? null : ImageIO.read(in);
        } catch (IOException | RuntimeException ignored) {
            return null;
        }
    }

    /** 1200x300 branded title banner; null if running without packaged assets. */
    public static BufferedImage banner() { load(); return banner; }

    /** 256x256 OpenWorld emblem used as the application window icon. */
    public static BufferedImage icon() { load(); return icon; }
}
