package studio.alpha.pulso;

import studio.alpha.pulso.audio.AudioTap;
import studio.alpha.pulso.audio.Models;
import studio.alpha.pulso.dsp.Timeline;
import studio.alpha.pulso.render.Look;
import studio.alpha.pulso.render.Style;

public final class Conductor {
    private static final double DISPLAY_LAG = .028;

    private final AudioTap tap;
    public final Models models;
    public final Settings settings;
    private final Look look = new Look();
    private final Style style = new Style();
    private final Timeline.Moment moment = new Timeline.Moment();
    private long last;
    private boolean live;

    Conductor(AudioTap tap, Models models, Settings settings) { this.tap = tap; this.models = models; this.settings = settings; }

    public Look frame(float width, float height, float[] safe) {
        long now = System.nanoTime();
        if (now - last < 3_000_000L) return look;
        float dt = last == 0 ? .016f : (now - last) * 1e-9f;
        last = now;
        live = tap.listen(now, DISPLAY_LAG - settings.offsetMs * .001, moment);
        settings.fill(style);
        boolean clear = safe != null && settings.safeArea;
        style.safeStart = clear ? safe[0] : 0;
        style.safeEnd = clear ? safe[1] : 0;
        float longSide = Math.max(1, Math.max(width, height)) * 2;
        look.update(live ? moment : null, tap.isPlaying(), dt, style, width / longSide, height / longSide);
        return look;
    }

    public Timeline.Moment moment() { return live ? moment : null; }
    public boolean isPlaying() { return tap.isPlaying(); }
    public boolean isSynced() { return tap.isSynced(); }
    public boolean isCompressed() { return tap.isCompressed(); }
}
