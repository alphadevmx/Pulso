package studio.alpha.pulso.audio;

import dev.amenhancer.plugin.api.PluginContext;
import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import studio.alpha.pulso.dsp.Analyzer;
import studio.alpha.pulso.dsp.Deep;
import studio.alpha.pulso.dsp.Ear;
import studio.alpha.pulso.dsp.Method;

public final class Models {
    private static final float BUSY = .55f;

    private final PluginContext context;
    final Ear.Weights light;
    private volatile Deep.Weights deep;
    private volatile Method method = Method.BLEND;
    private volatile boolean slow;
    private volatile float lead;
    private boolean requested;

    public Models(PluginContext context) {
        this.context = context;
        Ear.Weights small = null;
        try (InputStream in = new BufferedInputStream(context.openAsset("ear.bin"))) { small = new Ear.Weights(in); }
        catch (IOException missing) { context.log("Light model unavailable, using classic detection", missing); }
        light = small;
    }

    public synchronized void choose(Method wanted) {
        method = wanted;
        if (deep != null) slow = false;
        if (!wanted.needsDeep() || requested) return;
        requested = true;
        Thread loader = new Thread(new Runnable() { @Override public void run() { load(); } }, "pulso-model");
        loader.setDaemon(true);
        loader.setPriority(Thread.MIN_PRIORITY + 1);
        loader.start();
    }

    private void load() {
        try (InputStream in = new BufferedInputStream(context.openAsset("deep.bin"))) {
            Deep.Weights read = new Deep.Weights(in);
            if (Analyzer.warm(read)) deep = read;
            else busy(1);
        } catch (IOException | RuntimeException missing) { context.log("Large model unavailable, using the light one", missing); }
    }

    Method method() { return method; }
    Deep.Weights deep() { return slow ? null : deep; }

    void busy(float load) {
        if (load < BUSY || slow) return;
        slow = true;
        context.log("Large model too slow here (" + Math.round(load * 100) + " %), using the light one", null);
    }

    void lead(float seconds) { lead = seconds; }
    public float lead() { return lead; }
    public boolean isSlow() { return slow && method.needsDeep(); }
}
