package studio.alpha.pulso;

import android.content.Context;
import android.os.Build;
import dev.amenhancer.plugin.api.AmppPlugin;
import dev.amenhancer.plugin.api.PluginContext;
import dev.amenhancer.plugin.api.PluginSettingsSession;
import dev.amenhancer.plugin.api.PluginUnsupportedException;
import java.io.IOException;
import studio.alpha.pulso.audio.AudioTap;
import studio.alpha.pulso.audio.Models;
import studio.alpha.pulso.render.NativeBackground;
import studio.alpha.pulso.render.PlayerGradient;
import studio.alpha.pulso.ui.SettingsPage;

public final class PulsoPlugin extends AmppPlugin {
    private PluginContext context;
    private AudioTap tap;
    private Conductor conductor;
    private NativeBackground nativeBackground;

    @Override public void onLoad(PluginContext context) throws Exception {
        this.context = context;
        if (Build.VERSION.SDK_INT < 33) throw new PluginUnsupportedException("Pulso requiere Android 13 o superior (shaders AGSL)");
        Settings settings = new Settings(context.getDataDirectory());
        try { settings.load(); } catch (IOException unreadable) { context.log("Settings reset to defaults", unreadable); }
        Models models = new Models(context);
        models.choose(settings.method);
        tap = new AudioTap(context, models);
        conductor = new Conductor(tap, models, settings);
        PlayerGradient player = new PlayerGradient(context, conductor);
        nativeBackground = new NativeBackground(context, conductor, player);
        try {
            tap.install();
            player.install();
            nativeBackground.install();
        } catch (NoSuchMethodException missing) {
            throw new PluginUnsupportedException("Este Android no ofrece " + missing.getMessage());
        }
        final AudioTap closing = tap;
        context.onClose(new Runnable() { @Override public void run() { closing.close(); } });
        context.log("Prepared for " + context.getHostVersionName() + " (" + context.getHostVersionCode() + ")", null);
    }

    @Override public void onStart() {
        tap.start();
        nativeBackground.start();
        context.log("Listening", null);
    }

    @Override public void onStop() { nativeBackground.stop(); }

    @Override public PluginSettingsSession createSettings(Context page) { return new SettingsPage(page, context, conductor); }
}
