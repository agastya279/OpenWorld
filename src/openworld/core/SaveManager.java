package openworld.core;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InvalidClassException;
import java.io.ObjectInputFilter;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/**
 * Compressed world save/load and world slot management.
 *
 * <p>Save files use a magic + SHA-256 integrity header before the GZIP serialized payload,
 * and deserialization is restricted by a strict {@link ObjectInputFilter} allowlist so that
 * tampered or malicious save files cannot instantiate arbitrary classes. Legacy unheaded
 * v1.3 GZIP saves remain readable through the same filter.
 */
public final class SaveManager {
    private static final byte[] MAGIC = "OWSAVE02".getBytes(java.nio.charset.StandardCharsets.US_ASCII);
    private static final int FORMAT_VERSION = 2;
    private static final int HEADER_SIZE = MAGIC.length + 4 + 4 + 32;
    private static final int MAX_PAYLOAD = 64 * 1024 * 1024;
    private static final int MAX_FILE = MAX_PAYLOAD + HEADER_SIZE + 1024;

    /** Only these classes may be deserialized from a save file. */
    private static final ObjectInputFilter BASE_FILTER = ObjectInputFilter.Config.createFilter(
            "maxdepth=24;maxrefs=200000;maxbytes=67108864;maxarray=200000;"
            + "openworld.core.*;openworld.entity.*;openworld.world.*;"
            + "java.lang.Object;java.lang.String;java.lang.Integer;java.lang.Long;"
            + "java.lang.Boolean;java.lang.Double;java.lang.Number;java.lang.Enum;"
            + "java.util.ArrayList;java.util.HashMap;java.util.HashMap$Node;"
            + "java.util.Map$Entry;java.util.HashSet;!*");
    private static final ObjectInputFilter FILTER = BASE_FILTER;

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
        return upper.matches("COM[1-9]") || upper.matches("LPT[1-9]");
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

        ByteArrayOutputStream payload = new ByteArrayOutputStream();
        try (ObjectOutputStream out = new ObjectOutputStream(new GZIPOutputStream(payload))) {
            out.writeObject(new WorldInfo(world.name, world.mode.name(), world.seed,
                    world.player.level, world.day, System.currentTimeMillis(), world.gameOver));
            out.writeObject(world);
        }
        byte[] bytes = payload.toByteArray();
        if (bytes.length > MAX_PAYLOAD) {
            throw new IOException("World is too large to save (limit " + (MAX_PAYLOAD / (1024 * 1024)) + " MB)");
        }
        byte[] digest = sha256(bytes);

        try (DataOutputStream out = new DataOutputStream(new FileOutputStream(tmp))) {
            out.write(MAGIC);
            out.writeInt(FORMAT_VERSION);
            out.writeInt(bytes.length);
            out.write(digest);
            out.write(bytes);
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

    /** Opens a verified, filtered stream positioned at the serialized WorldInfo object. */
    private static ObjectInputStream openVerified(File file) throws IOException, ClassNotFoundException {
        if (file == null || !file.isFile()) {
            throw new IOException("Save file not found: " + (file == null ? "(null)" : file.getName()));
        }
        long size = file.length();
        if (size > MAX_FILE) throw new IOException("Save file is too large: " + file.getName());

        try (FileInputStream raw = new FileInputStream(file)) {
            byte[] prefix = raw.readNBytes(8);
            boolean modern = prefix.length == 8 && Arrays.equals(prefix, MAGIC);
            ObjectInputStream in;
            if (modern) {
                if (size < HEADER_SIZE) {
                    throw new IOException("Save file '" + file.getName() + "' is truncated or corrupted.");
                }
                DataInputStream header = new DataInputStream(raw);
                int version = header.readInt();
                int length = header.readInt();
                if (version != FORMAT_VERSION) {
                    throw new IOException("Unsupported save format version " + version + " in " + file.getName());
                }
                if (length < 0 || length > MAX_PAYLOAD || length != size - HEADER_SIZE) {
                    throw new IOException("Save file '" + file.getName() + "' has an invalid payload length.");
                }
                byte[] expected = header.readNBytes(32);
                byte[] payload = raw.readNBytes(length);
                if (payload.length != length || !MessageDigest.isEqual(expected, sha256(payload))) {
                    throw new IOException("Save file '" + file.getName()
                            + "' failed its integrity check and was not loaded.");
                }
                in = new ObjectInputStream(new GZIPInputStream(new ByteArrayInputStream(payload)));
            } else if (prefix.length >= 2 && (prefix[0] & 0xFF) == 0x1f && (prefix[1] & 0xFF) == 0x8b) {
                // Legacy v1.3 save: no integrity header, but still filtered against unsafe classes.
                in = new ObjectInputStream(new GZIPInputStream(new FileInputStream(file)));
            } else {
                throw new IOException("Not an OpenWorld! save file: " + file.getName());
            }
            in.setObjectInputFilter(FILTER);
            return in;
        }
    }

    public static World load(File file) throws IOException, ClassNotFoundException {
        try (ObjectInputStream in = openVerified(file)) {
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
        File[] files = directory.listFiles((d, n) -> n.endsWith(".ow")
                && !n.endsWith(".tmp") && new File(d, n).length() <= MAX_FILE);
        if (files == null) return out;
        Arrays.sort(files, Comparator.comparingLong(File::lastModified).reversed());
        for (File f : files) {
            try (ObjectInputStream in = openVerified(f)) {
                Object o = in.readObject();
                if (o instanceof WorldInfo) out.add((WorldInfo) o);
            } catch (Exception ignored) {
                // Skip corrupt, tampered or foreign save files.
            }
        }
        return out;
    }

    /** Deletes only files inside the configured save directory, plus stale temp files. */
    public static boolean delete(File file) {
        if (file == null) return false;
        File parent = file.getAbsoluteFile().getParentFile();
        if (parent == null || !parent.equals(directory.getAbsoluteFile())) return false;
        File tmp = new File(parent, file.getName() + ".tmp");
        if (tmp.exists()) tmp.delete();
        return !file.exists() || file.delete();
    }

    private static byte[] sha256(byte[] data) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(data);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }
}
