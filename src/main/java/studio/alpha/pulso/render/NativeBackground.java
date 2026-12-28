package studio.alpha.pulso.render;

import android.app.Activity;
import android.app.Application;
import android.graphics.Bitmap;
import android.graphics.Rect;
import android.graphics.RenderEffect;
import android.graphics.RuntimeShader;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.Choreographer;
import android.view.RoundedCorner;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.view.inspector.WindowInspector;
import dev.amenhancer.plugin.api.PluginContext;
import dev.amenhancer.plugin.api.PluginObservation;
import dev.amenhancer.plugin.api.PluginObserver;
import java.util.ArrayList;
import java.util.List;
import studio.alpha.pulso.Conductor;

public final class NativeBackground implements Choreographer.FrameCallback, Application.ActivityLifecycleCallbacks {
    private static final String VIEW = "background_layers", MOTION = "motion_switcher";
    private static final String OWNER = "com.apple.android.music.player.LyricsBackgroundLayerView";
    private static final long SCAN_MS = 300, RETRY_MS = 1000;
    private static final long FULL_RATE = 10_000_000L, HALF_RATE = 27_000_000L;
    private static final int EAGER = 25, PATIENCE = 50;

    private static final class Target {
        final View view; final boolean motion;
        boolean found, lit;
        Target(View view, boolean motion) { this.view = view; this.motion = motion; }
    }

    private final PluginContext context;
    private final Conductor conductor;
    private final PlayerGradient player;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final Runnable wake = new Runnable() { @Override public void run() { wake(); } };
    private final Runnable step = new Runnable() { @Override public void run() { step(System.nanoTime()); } };
    private final Rect visible = new Rect();
    private final float[] safe = new float[2];
    private final List<Target> targets = new ArrayList<>();
    private RuntimeShader shader;
    private int id, motionId, misses, failures;
    private long scanned, retryAt, played, painted;
    private boolean open, running;

    public NativeBackground(PluginContext context, Conductor conductor, PlayerGradient player) {
        this.context = context; this.conductor = conductor; this.player = player;
    }

    public void install() {
        try {
            Class<?> owner = Class.forName(OWNER, false, context.getHostClassLoader());
            context.getHooks().observe(owner.getDeclaredMethod("setArtwork", Bitmap.class), new PluginObserver() {
                @Override public void after(PluginObservation call) { main.post(wake); }
            });
        } catch (ReflectiveOperationException | LinkageError other) {
            context.log("Cover changes not observable, scanning only", null);
        }
    }

    public void start() {
        Application app = context.getApplication();
        id = app.getResources().getIdentifier(VIEW, "id", context.getHostPackageName());
        motionId = app.getResources().getIdentifier(MOTION, "id", context.getHostPackageName());
        if (id == 0) { context.log("Native background not present in this Apple Music build", null); return; }
        open = true;
        app.registerActivityLifecycleCallbacks(this);
        wake();
    }

    public void stop() {
        open = false;
        context.getApplication().unregisterActivityLifecycleCallbacks(this);
        main.removeCallbacks(wake);
        main.removeCallbacks(step);
        for (Target t : targets) dim(t);
        targets.clear();
    }

    private void wake() {
        misses = 0;
        scanned = -SCAN_MS;
        if (!open || running) return;
        running = true;
        main.post(step);
    }

    @Override public void doFrame(long time) { step(time); }

    private void step(long frame) {
        if (!open) { running = false; return; }
        long now = SystemClock.uptimeMillis();
        boolean drawn = false;
        try {
            if (misses > 0 || now - scanned >= SCAN_MS) { scanned = now; scan(); }
            drawn = draw(now, frame);
        } catch (Throwable error) {
            retryAt = now + RETRY_MS;
            if (failures++ == 0) context.log("Background frame skipped", error);
        }
        if (drawn) {
            misses = 0;
            boolean playing = conductor.isPlaying();
            if (playing) played = now;
            if (playing || now - played < 2500) Choreographer.getInstance().postFrameCallback(this);
            else main.postDelayed(step, 120);
        } else if (++misses < PATIENCE || anyWindow()) main.postDelayed(step, misses < EAGER ? 40 : 300);
        else running = false;
    }

    private static boolean anyWindow() {
        for (View root : WindowInspector.getGlobalWindowViews()) if (root.getWindowVisibility() == View.VISIBLE) return true;
        return false;
    }

    private void scan() {
        for (Target t : targets) t.found = false;
        for (View root : WindowInspector.getGlobalWindowViews()) if (root.getWindowVisibility() == View.VISIBLE) collect(root);
        for (int i = targets.size() - 1; i >= 0; i--) if (!targets.get(i).found) dim(targets.remove(i));
    }

    private void collect(View v) {
        if (v.getVisibility() != View.VISIBLE) return;
        int own = v.getId();
        if (own == id || own == motionId && motionId != 0) {
            Target known = null;
            for (Target t : targets) if (t.view == v) known = t;
            if (known == null) targets.add(known = new Target(v, own != id));
            known.found = true;
            return;
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0, n = g.getChildCount(); i < n; i++) collect(g.getChildAt(i));
        }
    }

    private boolean usable(Target t) {
        View v = t.view;
        return v.isAttachedToWindow() && v.isShown() && v.getAlpha() > 0 && v.getWidth() > 0 && v.getHeight() > 0
            && v.getGlobalVisibleRect(visible) && visible.height() * 8 > v.getHeight()
            && (!t.motion || conductor.settings.overMotion);
    }

    private boolean draw(long now, long frame) {
        boolean wanted = conductor.settings.enabled && now >= retryAt && !player.isDrawing(System.nanoTime()), any = false;
        boolean due = Math.abs(frame - painted) >= (conductor.settings.smooth ? FULL_RATE : HALF_RATE);
        if (due) painted = frame;
        for (int i = 0; i < targets.size(); i++) {
            Target t = targets.get(i);
            if (!wanted || !usable(t)) { dim(t); continue; }
            any = true;
            if (!due && t.lit) continue;
            View v = t.view;
            if (shader == null) shader = new RuntimeShader(PulsoShader.filter());
            SafeArea.read(v, safe);
            Uniforms.apply(shader, conductor.frame(v.getWidth(), v.getHeight(), safe), t.motion);
            shader.setFloatUniform("viewSize", v.getWidth(), v.getHeight());
            shader.setFloatUniform("viewCorner", corner(v));
            v.setRenderEffect(RenderEffect.createRuntimeShaderEffect(shader, "content"));
            t.lit = true;
        }
        return any;
    }

    private static float corner(View v) {
        float r = 28 * v.getResources().getDisplayMetrics().density;
        WindowInsets insets = v.getRootWindowInsets();
        RoundedCorner c = insets == null ? null : insets.getRoundedCorner(RoundedCorner.POSITION_TOP_LEFT);
        if (c != null) r = Math.max(r, c.getRadius() * 1.08f);
        return Math.min(r, Math.min(v.getWidth(), v.getHeight()) * .5f);
    }

    private static void dim(Target t) {
        if (!t.lit) return;
        t.lit = false;
        t.view.setRenderEffect(null);
    }

    @Override public void onActivityStarted(Activity activity) { wake(); }
    @Override public void onActivityResumed(Activity activity) { wake(); }
    @Override public void onActivityCreated(Activity activity, Bundle state) {}
    @Override public void onActivityPaused(Activity activity) {}
    @Override public void onActivityStopped(Activity activity) {}
    @Override public void onActivitySaveInstanceState(Activity activity, Bundle state) {}
    @Override public void onActivityDestroyed(Activity activity) {}
}
