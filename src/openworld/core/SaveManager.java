package openworld.core;

import java.io.File;
import java.io.InvalidClassException;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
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

    /** Sanitizes a world name into a safe filename stem on Windows, macOS and Linux. */
    public static String safeName(String name) {
        String cleaned = (name == null ? "" : name)
                .replaceAll("[^A-Za-z0-9 _()-]", "")
                .trim()
                .replaceAll("\\s+", " ");
        cleaned = cleaned.replaceAll("[ .]+$", "");
        if (cleaned.length() > 60) cleaned = cleaned.substring(0, 60).replaceAll("[ .]+$", "");
        if (cleaned.isEmpty()) cleaned = "World";
        String upper = cleaned.toUpperCase(Locale.ROOT);
        if (isWindowsReserved(upper)) cleaned = cleaned + "_world";
        return cleaned;
    }

    private static boolean isWindowsReserved(String upper) {
        if (upper.equals("CON") || upper.equals("PRN") || upper.equals("AUX") || upper.equals("NUL")) return true;
        if (upper.matches("COM[1-9]") || upper.matches("LPT[1-9]")) return true;
        return false;
    }

    public static File fileFor(String name) {
        return new File(directory, safeName(name) + ".ow");
    }

    public static boolean exists(String name) { return fileFor(name).exists(); }

    public static String uniqueName(String desired) {
        String base = (desired == null || desired.trim().isEmpty()) ? "New World" : desired.trim();
        if (!exists(base)) return base;
        int i = 2;
        while (exists(base + " (" + i + ")")) i++;
        return base + " (" + i + ")";
    }

    public static void save(World world) throws IOException {
        directory.mkdirs();
        File file = fileFor(world.name);
        File tmp = new File(directory, file.getName() + ".tmp");
        try (ObjectOutputStream out = new ObjectOutputStream(
                new GZIPOutputStream(new FileOutputStream(tmp)))) {
            out.writeObject(new WorldInfo(world.name, world.mode.name(), world.seed,
                    world.player.level, world.day, System.currentTimeMillis(), world.gameOver));
            out.writeObject(world);
        }
        try {
            Files.move(tmp.toPath(), file.toPath(),
                    StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException ex) {
            Files.move(tmp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ex) {
            if (!tmp.renameTo(file)) {
                throw new IOException("Could not replace save file " + file.getName(), ex);
            }
        }
    }

    public static World load(File file) throws IOException, ClassNotFoundException {
        if (file == null || !file.isFile()) {
            throw new IOException("Save file not found: " + (file == null ? "(null)" : file.getName()));
        }
        try (ObjectInputStream in = new ObjectInputStream(new GZIPInputStream(new FileInputStream(file)))) {
            Object header = in.readObject();
            if (!(header instanceof WorldInfo)) {
                throw new IOException("Not an OpenWorld! save file: " + file.getName());
            }
            World world = (World) in.readObject();
            if (world == null || world.player == null || world.mode == null) {
                throw new IOException("Save file is incomplete or damaged: " + file.getName());
            }
            if (world.chunks != null) {
                for (Object key : world.chunks.keySet()) {
                    if (!(key instanceof Long)) {
                        throw new IOException("Save '" + file.getName()
                                + "' was created by an older side-view version of OpenWorld! "
                                + "Please create a new top-down world.");
                    }
                }
            }
            world.restore();
            return world;
        } catch (InvalidClassException e) {
            throw new IOException("World '" + file.getName()
                    + "' was saved by an older, incompatible version of OpenWorld! and cannot be loaded.", e);
        } catch (ClassCastException | NegativeArraySizeException | IndexOutOfBoundsException e) {
            throw new IOException("Save file '" + file.getName() + "' is corrupted or incompatible.", e);
        } catch (java.io.StreamCorruptedException | java.io.EOFException e) {
            throw new IOException("Save file '" + file.getName() + "' is truncated or corrupted.", e);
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
        return file != null && (!file.exists() || file.delete());
    }
}
