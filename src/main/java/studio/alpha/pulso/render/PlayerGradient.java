package studio.alpha.pulso.render;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RuntimeShader;
import android.graphics.Shader;
import android.os.Looper;
import android.util.DisplayMetrics;
import dev.amenhancer.plugin.api.AmppPlugin;
import dev.amenhancer.plugin.api.PluginCall;
import dev.amenhancer.plugin.api.PluginContext;
import dev.amenhancer.plugin.api.PluginHook;
import dev.amenhancer.plugin.api.PluginObservation;
import dev.amenhancer.plugin.api.PluginObserver;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import studio.alpha.pulso.Conductor;

public final class PlayerGradient {
    private static final String PACKAGE = "dev.amenhancer.player.background.";
    private static final String LAST_UNIFORM = "toneAndZoom";

    private final PluginContext context;
    private final Conductor conductor;
    private final Set<RuntimeShader> extended = Collections.newSetFromMap(Collections.synchronizedMap(new WeakHashMap<RuntimeShader, Boolean>()));
    private final Set<Object> handled = Collections.newSetFromMap(Collections.synchronizedMap(new WeakHashMap<Object, Boolean>()));
    private final Map<String, String> programs = new HashMap<>();
    private volatile String hostProgram;
    private volatile long drawn;
    private final float[] safe = new float[2];
    private long measured;
    private boolean reported;

    public PlayerGradient(PluginContext context, Conductor conductor) { this.context = context; this.conductor = conductor; }

    public boolean isDrawing(long now) { return drawn != 0 && now - drawn < 1_000_000_000L; }

    public void install() throws NoSuchMethodException {
        context.getHooks().hook(RuntimeShader.class.getDeclaredConstructor(String.class), false, new PluginHook() {
            @Override public void before(PluginCall call) {
                Object source = call.getArguments()[0];
                if (!(source instanceof String) || !PulsoShader.isHostGradient((String) source)) return;
                hostProgram = (String) source;
                String program = program((String) source);
                if (program != null) call.getArguments()[0] = program;
            }
            @Override public void after(PluginCall call) {
                Object source = call.getArguments()[0];
                if (call.getThrowable() == null && source instanceof String && ((String) source).contains(PulsoShader.MARK)
                    && ((String) source).contains(LAST_UNIFORM)) extended.add((RuntimeShader) call.getReceiver());
            }
        });
        context.getHooks().observe(RuntimeShader.class.getDeclaredMethod("setFloatUniform", String.class, float.class, float.class, float.class),
            new PluginObserver() {
                @Override public void before(PluginObservation call) {
                    if (!LAST_UNIFORM.equals(call.getArguments()[0])) return;
                    RuntimeShader shader = (RuntimeShader) call.getReceiver();
                    if (!extended.contains(shader)) return;
                    try { light(shader); } catch (Throwable error) { report("Gradient update failed", error); }
                }
            });
        optional();
    }

    private void light(RuntimeShader shader) {
        if (Looper.myLooper() != Looper.getMainLooper()) return;
        DisplayMetrics screen = context.getApplication().getResources().getDisplayMetrics();
        long now = System.nanoTime();
        if (now - measured > 200_000_000L) { measured = now; SafeArea.readWindow(safe); }
        Uniforms.apply(shader, conductor.frame(screen.widthPixels, screen.heightPixels, safe), false);
        drawn = System.nanoTime();
    }

    private String program(String source) {
        synchronized (programs) {
            if (programs.containsKey(source)) return programs.get(source);
            String result = PulsoShader.extend(source);
            try {
                if (result == null) context.log("The player gradient changed shape; update Pulso", null);
                else new RuntimeShader(result);
            } catch (Throwable rejected) {
                context.log("This device rejected the extended gradient", rejected);
                result = null;
            }
            programs.put(source, result);
            return result;
        }
    }

    private void optional() {
        ClassLoader loader = AmppPlugin.class.getClassLoader();
        try {
            for (Method m : Class.forName(PACKAGE + "MeshFrameClockKt", false, loader).getDeclaredMethods()) {
                if (!m.getName().equals("runMeshFrames") || m.getParameterTypes().length == 0 || m.getParameterTypes()[0] != long.class) continue;
                context.getHooks().hook(m, false, new PluginHook() {
                    @Override public void before(PluginCall call) {
                        Object[] args = call.getArguments();
                        if (conductor.settings.enabled && conductor.settings.smooth && args[0].equals(33_333_333L)) args[0] = 16_666_667L;
                    }
                });
            }
        } catch (ClassNotFoundException older) { return; } catch (Throwable error) { report("60 fps unavailable", error); }
        try {
            final Class<?> renderer = Class.forName(PACKAGE + "MeshGradientRenderer", false, loader);
            for (Method m : renderer.getDeclaredMethods()) {
                if (m.getName().startsWith("updateArtworkUniforms")) context.getHooks().deoptimize(m);
                Class<?>[] types = m.getParameterTypes();
                if (!m.getName().startsWith("draw") || types.length < 5 || types[0] != Canvas.class) continue;
                context.getHooks().observe(m, new PluginObserver() {
                    @Override public void before(PluginObservation call) {
                        Object target = call.getReceiver();
                        if (target == null || !renderer.isInstance(target) || !handled.add(target)) return;
                        try { adopt(renderer, target); } catch (Throwable error) { report("Current cover starts reacting on the next track", error); }
                    }
                });
            }
        } catch (Throwable error) { report("Current cover starts reacting on the next track", error); }
    }

    private void adopt(Class<?> type, Object target) throws Exception {
        Field shaderField = field(type, "shader");
        if (extended.contains((RuntimeShader) shaderField.get(target))) return;
        String source = hostProgram;
        if (source == null) {
            Field constant = field(Class.forName(PACKAGE + "ShaderSource", false, type.getClassLoader()), "MESH_SHADER");
            source = (String) constant.get(null);
        }
        if (!PulsoShader.isHostGradient(source)) return;
        String program = program(source);
        if (program == null) return;
        Shader album = (Shader) field(type, "album").get(target), lyrics = (Shader) field(type, "behindLyrics").get(target);
        Object textures = field(type, "textures").get(target);
        Bitmap regular = (Bitmap) field(textures.getClass(), "regular").get(textures);
        RuntimeShader twin = new RuntimeShader(program);
        twin.setInputShader("albumTexture", album);
        twin.setInputShader("blendTexture", lyrics);
        twin.setInputShader("incomingTexture", album);
        twin.setInputShader("incomingLyrics", lyrics);
        twin.setFloatUniform("incomingMix", 0f);
        twin.setFloatUniform("textureSize", regular.getWidth(), regular.getHeight());
        Field incoming = field(type, "incoming"), mix = field(type, "incomingMix"), recorded = field(type, "recordedFrame"), paint = field(type, "paint");
        incoming.set(target, null);
        mix.setFloat(target, 0f);
        recorded.set(target, null);
        shaderField.set(target, twin);
        ((Paint) paint.get(target)).setShader(twin);
        extended.add(twin);
    }

    private static Field field(Class<?> type, String name) throws NoSuchFieldException {
        Field f = type.getDeclaredField(name);
        f.setAccessible(true);
        return f;
    }

    private void report(String message, Throwable error) {
        if (reported) return;
        reported = true;
        context.log(message, error);
    }
}
