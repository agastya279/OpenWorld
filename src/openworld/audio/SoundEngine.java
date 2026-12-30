package openworld.audio;

import openworld.core.Settings;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.SourceDataLine;

/** Small synthesized sound effects — no external audio assets required. */
public final class SoundEngine {
    private static final AudioFormat FORMAT = new AudioFormat(22050, 8, 1, true, false);

    private SoundEngine() {}

    public static void play(String type) {
        if (!Settings.sound) return;
        double[] spec = spec(type);
        if (spec == null) return;
        try {
            double freq = spec[0], endFreq = spec[1], duration = spec[2], vol = spec[3];
            int n = (int) (FORMAT.getSampleRate() * duration);
            byte[] buf = new byte[n];
            for (int i = 0; i < n; i++) {
                double t = (double) i / n;
                double f = freq + (endFreq - freq) * t;
                double env = Math.pow(1 - t, 1.4);
                double noise = type.equals("mine") || type.equals("explode") || type.equals("hit")
                        ? (Math.random() * 2 - 1) * 0.35 : 0;
                double s = (Math.sin(2 * Math.PI * f * i / FORMAT.getSampleRate()) * (1 - Math.abs(noise)) + noise)
                        * env * vol;
                buf[i] = (byte) Math.max(-127, Math.min(127, s * 120));
            }
            SourceDataLine line = AudioSystem.getSourceDataLine(FORMAT);
            line.open(FORMAT);
            line.start();
            line.write(buf, 0, buf.length);
            line.drain();
            line.stop();
            line.close();
        } catch (Exception ignored) {
            // Audio device may be unavailable (e.g. headless server).
        }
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
            default:          return null;
        }
    }
}
