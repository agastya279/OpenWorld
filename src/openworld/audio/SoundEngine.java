package openworld.audio;

import openworld.core.Settings;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.SourceDataLine;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.SynchronousQueue;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Small synthesized sound effects — no external audio assets required.
 * <p>
 * PCM buffers are synthesized once and cached per sound type, and playback runs on a bounded
 * pool of daemon threads so audio device I/O (line open / write / drain) never stalls the
 * game loop or the Swing event dispatch thread.
 */
public final class SoundEngine {
    private static final AudioFormat FORMAT = new AudioFormat(22050, 8, 1, true, false);
    private static final int MAX_VOICES = 8;

    private static final Map<String, byte[]> CACHE = new ConcurrentHashMap<>();
    private static final AtomicInteger THREAD_IDS = new AtomicInteger();

    private static final ExecutorService POOL = new ThreadPoolExecutor(
            0, MAX_VOICES, 30L, TimeUnit.SECONDS, new SynchronousQueue<>(),
            new ThreadFactory() {
                @Override public Thread newThread(Runnable r) {
                    Thread t = new Thread(r, "openworld-sfx-" + THREAD_IDS.incrementAndGet());
                    t.setDaemon(true);
                    return t;
                }
            },
            new ThreadPoolExecutor.DiscardPolicy());

    private SoundEngine() {}

    /** Plays a sound effect asynchronously; returns immediately. Safe in headless environments. */
    public static void play(String type) {
        if (!Settings.sound) return;
        double[] s = spec(type);
        if (s == null) return;
        final String key = type;
        final float gain = Settings.clampVolume(Settings.volume) / 100.0f;
        if (gain <= 0f) return;
        try {
            POOL.execute(() -> renderAndPlay(key, s, gain));
        } catch (Exception ignored) {
            // Executor saturated or shut down — dropping a sound is better than stalling the game.
        }
    }

    /** Synthesizes (or returns the cached) PCM buffer for a sound type. Package-private for tests. */
    static byte[] pcm(String type) {
        double[] s = spec(type);
        if (s == null) return null;
        return CACHE.computeIfAbsent(type, k -> synthesize(k, s));
    }

    /** Visible for tests: number of cached PCM presets. */
    static int cachedCount() { return CACHE.size(); }

    private static void renderAndPlay(String type, double[] s, float gain) {
        SourceDataLine line = null;
        try {
            byte[] pcm = pcm(type);
            byte[] out = gain >= 0.999f ? pcm : scale(pcm, gain);
            line = AudioSystem.getSourceDataLine(FORMAT);
            line.open(FORMAT);
            line.start();
            line.write(out, 0, out.length);
            line.drain();
        } catch (Throwable ignored) {
            // Audio device may be unavailable (e.g. headless server or no sound card).
        } finally {
            if (line != null) {
                try { line.stop(); } catch (Throwable ignored) {}
                try { line.close(); } catch (Throwable ignored) {}
            }
        }
    }

    /** Scales signed 8-bit PCM samples by gain in [0, 1] (FORMAT is signed 8-bit). */
    static byte[] scale(byte[] pcm, float gain) {
        float g = Math.max(0f, Math.min(1f, gain));
        byte[] out = new byte[pcm.length];
        for (int i = 0; i < pcm.length; i++) {
            int v = Math.round(pcm[i] * g);
            out[i] = (byte) Math.max(-128, Math.min(127, v));
        }
        return out;
    }

    private static byte[] synthesize(String type, double[] spec) {
        double freq = spec[0], endFreq = spec[1], duration = spec[2], vol = spec[3];
        int rate = (int) FORMAT.getSampleRate();
        int n = (int) (rate * duration);
        byte[] buf = new byte[n];
        double phase = 0;
        java.util.Random rng = new java.util.Random(type.hashCode() * 31L);
        for (int i = 0; i < n; i++) {
            double t = (double) i / n;
            double f = freq + (endFreq - freq) * t;
            phase += 2.0 * Math.PI * f / rate;
            double env = Math.pow(1 - t, 1.4);
            boolean noisy = type.equals("mine") || type.equals("explode") || type.equals("hit")
                    || type.equals("thunder");
            double noise = noisy ? (rng.nextDouble() * 2 - 1) * 0.35 : 0;
            double wave = type.equals("levelup") ? Math.sin(phase) * 0.8 + Math.sin(phase * 2) * 0.2
                    : Math.sin(phase);
            double val = (wave * (1 - Math.abs(noise)) + noise) * env * vol;
            buf[i] = (byte) Math.max(-127, Math.min(127, val * 120));
        }
        return buf;
    }

    private static double[] spec(String type) {
        switch (type) {
            case "mine":      return new double[]{190, 95, 0.09, 0.45};
            case "place":     return new double[]{320, 220, 0.07, 0.40};
            case "pickup":    return new double[]{620, 980, 0.08, 0.35};
            case "hurt":      return new double[]{240, 90, 0.18, 0.65};
            case "hit":       return new double[]{150, 70, 0.10, 0.55};
            case "kill":      return new double[]{420, 160, 0.20, 0.50};
            case "levelup":   return new double[]{520, 1040, 0.32, 0.55};
            case "eat":       return new double[]{260, 340, 0.12, 0.35};
            case "explode":   return new double[]{110, 35, 0.38, 0.90};
            case "bow":       return new double[]{480, 260, 0.12, 0.35};
            case "craft":     return new double[]{440, 660, 0.10, 0.40};
            case "death":     return new double[]{300, 60, 0.65, 0.70};
            case "click":     return new double[]{700, 520, 0.04, 0.25};
            case "thunder":   return new double[]{95, 32, 0.85, 0.85};
            case "loot":      return new double[]{580, 1180, 0.28, 0.55};
            default:          return null;
        }
    }
}
