package studio.alpha.pulso;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.Properties;
import studio.alpha.pulso.dsp.Method;
import studio.alpha.pulso.render.Scheme;
import studio.alpha.pulso.render.Style;

public final class Settings {
    private static final String[] PARTS = { "kick", "snare", "hat" };
    private static final int[][] USUAL_SIZE = { { 155, 200, 100 }, { 100, 100, 100 }, { 100, 100, 75 } };
    private static final int[][] USUAL_BLUR = { { 100, 50, 100 }, { 100, 0, 35 }, { 100, 50, 35 } };

    public volatile boolean enabled = true, smooth = true, calm, overMotion;
    public boolean safeArea = true;
    public final boolean[] shown = { true, true, false };
    public int amount = 100;
    public int offsetMs;
    public Scheme scheme = Scheme.HALO;
    public Method method = Method.BLEND;
    private final int[][] size = new int[Scheme.values().length][PARTS.length], blur = new int[Scheme.values().length][PARTS.length];
    private final File file;

    Settings(File directory) {
        file = new File(directory, "pulso.properties");
        for (Scheme s : Scheme.values()) reset(s);
    }

    public static int usualSize(Scheme s, int kind) { return USUAL_SIZE[s.ordinal()][kind]; }
    public static int usualBlur(Scheme s, int kind) { return USUAL_BLUR[s.ordinal()][kind]; }
    public int size(Scheme s, int kind) { return size[s.ordinal()][kind]; }
    public int blur(Scheme s, int kind) { return blur[s.ordinal()][kind]; }
    public void size(Scheme s, int kind, int percent) { size[s.ordinal()][kind] = percent; }
    public void blur(Scheme s, int kind, int percent) { blur[s.ordinal()][kind] = percent; }
    public void reset(Scheme s) {
        for (int k = 0; k < PARTS.length; k++) {
            size(s, k, usualSize(s, k));
            blur(s, k, usualBlur(s, k));
        }
    }

    void fill(Style style) {
        style.amount = enabled ? amount * .01f : 0;
        style.calm = calm;
        style.scheme = scheme;
        for (int k = 0; k < PARTS.length; k++) {
            style.shown[k] = shown[k];
            style.size[k] = size(scheme, k) * .01f;
            style.blur[k] = blur(scheme, k) * .01f;
        }
    }

    void load() throws IOException {
        if (!file.isFile()) return;
        Properties p = new Properties();
        try (FileInputStream in = new FileInputStream(file)) { p.load(in); }
        enabled = !"false".equals(p.getProperty("enabled"));
        smooth = !"false".equals(p.getProperty("smooth"));
        calm = "true".equals(p.getProperty("calm"));
        overMotion = "true".equals(p.getProperty("overMotion"));
        safeArea = !"false".equals(p.getProperty("safeArea"));
        amount = number(p, "amount", 100, 0, 150);
        offsetMs = number(p, "offsetMs", 0, -300, 300);
        try { scheme = Scheme.valueOf(p.getProperty("scheme", "")); } catch (IllegalArgumentException older) { scheme = Scheme.HALO; }
        try { method = Method.valueOf(p.getProperty("method", "")); } catch (IllegalArgumentException older) { method = Method.BLEND; }
        for (int k = 0; k < PARTS.length; k++) {
            shown[k] = Boolean.parseBoolean(p.getProperty(PARTS[k], "" + shown[k]));
            for (Scheme s : Scheme.values()) {
                size(s, k, number(p, key(s, k, "size"), usualSize(s, k), Style.MIN_SIZE, Style.MAX_SIZE));
                blur(s, k, number(p, key(s, k, "blur"), usualBlur(s, k), 0, 100));
            }
        }
    }

    private static String key(Scheme s, int kind, String what) { return s.name() + "." + PARTS[kind] + "." + what; }

    private static int number(Properties p, String key, int fallback, int min, int max) {
        try { return Math.max(min, Math.min(max, Integer.parseInt(p.getProperty(key, "").trim()))); }
        catch (NumberFormatException invalid) { return fallback; }
    }

    public Properties snapshot() {
        Properties p = new Properties();
        p.setProperty("enabled", "" + enabled);
        p.setProperty("smooth", "" + smooth);
        p.setProperty("calm", "" + calm);
        p.setProperty("overMotion", "" + overMotion);
        p.setProperty("safeArea", "" + safeArea);
        p.setProperty("amount", "" + amount);
        p.setProperty("offsetMs", "" + offsetMs);
        p.setProperty("scheme", scheme.name());
        p.setProperty("method", method.name());
        for (int k = 0; k < PARTS.length; k++) {
            p.setProperty(PARTS[k], "" + shown[k]);
            for (Scheme s : Scheme.values()) {
                p.setProperty(key(s, k, "size"), "" + size(s, k));
                p.setProperty(key(s, k, "blur"), "" + blur(s, k));
            }
        }
        return p;
    }

    public synchronized void write(Properties p) throws IOException {
        File temp = new File(file.getPath() + ".tmp");
        try (FileOutputStream out = new FileOutputStream(temp)) { p.store(out, null); }
        if (!temp.renameTo(file)) throw new IOException("Could not replace " + file.getName());
    }
}
