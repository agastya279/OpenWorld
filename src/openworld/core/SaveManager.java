package openworld.core;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/** Compressed world save/load and world slot management. */
public final class SaveManager {
    private static File directory = new File(System.getProperty("user.home"), ".openworld/worlds");

    private SaveManager() {}

    public static void setDirectory(File dir) { directory = dir; }
    public static File directory() { return directory; }

    public static final class WorldInfo implements java.io.Serializable {
        private static final long serialVersionUID = 1L;
        public final String name;
        public final String mode;
        public final long seed;
        public final int level;
        public final int day;
        public final long lastPlayed;
        public final boolean gameOver;

        public WorldInfo(String name, String mode, long seed, int level, int day,
                         long lastPlayed, boolean gameOver) {
            this.name = name; this.mode = mode; this.seed = seed;
            this.level = level; this.day = day;
            this.lastPlayed = lastPlayed; this.gameOver = gameOver;
        }
    }

    public static String safeName(String name) {
        return name.replaceAll("[^A-Za-z0-9 _-]", "").trim().replaceAll("\\s+", "_");
    }

    public static File fileFor(String name) {
        return new File(directory, safeName(name) + ".ow");
    }

    public static boolean exists(String name) { return fileFor(name).exists(); }

    public static String uniqueName(String desired) {
        String base = desired.trim();
        if (!exists(base)) return base;
        int i = 2;
        while (exists(base + " (" + i + ")")) i++;
        return base + " (" + i + ")";
    }

    public static void save(World world) throws IOException {
        directory.mkdirs();
        File file = fileFor(world.name);
        File tmp = new File(directory, file.getName() + ".tmp");
        try (ObjectOutputStream out = new ObjectOutputStream(new GZIPOutputStream(new FileOutputStream(tmp)))) {
            out.writeObject(new WorldInfo(world.name, world.mode.name(), world.seed,
                    world.player.level, world.day, System.currentTimeMillis(), world.gameOver));
            out.writeObject(world);
        }
        if (file.exists() && !file.delete()) throw new IOException("Could not replace " + file);
        if (!tmp.renameTo(file)) throw new IOException("Could not rename save to " + file);
    }

    public static World load(File file) throws IOException, ClassNotFoundException {
        try (ObjectInputStream in = new ObjectInputStream(new GZIPInputStream(new FileInputStream(file)))) {
            in.readObject(); // header
            World world = (World) in.readObject();
            world.restore();
            return world;
        }
    }

    public static List<WorldInfo> list() {
        List<WorldInfo> out = new ArrayList<>();
        if (!directory.exists()) return out;
        File[] files = directory.listFiles((d, n) -> n.endsWith(".ow"));
        if (files == null) return out;
        Arrays.sort(files, Comparator.comparingLong(File::lastModified).reversed());
        for (File f : files) {
            try (ObjectInputStream in = new ObjectInputStream(new GZIPInputStream(new FileInputStream(f)))) {
                Object o = in.readObject();
                if (o instanceof WorldInfo) out.add((WorldInfo) o);
            } catch (Exception ignored) {
                // Skip corrupt or foreign save files.
            }
        }
        return out;
    }

    public static boolean delete(File file) {
        return file.exists() && file.delete();
    }
}
