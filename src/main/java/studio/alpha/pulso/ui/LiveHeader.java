package studio.alpha.pulso.ui;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.view.View;
import studio.alpha.pulso.Conductor;
import studio.alpha.pulso.dsp.Timeline;

final class LiveHeader extends View {
    private final Conductor conductor;
    private final Text text;
    private final Skin skin;
    private final View[] followers;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private boolean running = true;

    LiveHeader(Skin skin, Conductor conductor, Text text, View... followers) {
        super(skin.context);
        this.skin = skin; this.conductor = conductor; this.text = text; this.followers = followers;
    }

    void stop() { running = false; }

    @Override protected void onMeasure(int w, int h) { setMeasuredDimension(MeasureSpec.getSize(w), (int) (58 * skin.sp)); }

    @Override protected void onDraw(Canvas c) {
        conductor.frame(getWidth(), getHeight(), null);
        paint(c, conductor.moment(), conductor.isCompressed(), conductor.isSynced());
        if (!running || !isAttachedToWindow()) return;
        for (View v : followers) v.postInvalidateOnAnimation();
        postInvalidateOnAnimation();
    }

    void paint(Canvas c, Timeline.Moment now, boolean compressed, boolean synced) {
        String title, detail;
        if (now == null) {
            title = "\u2013 BPM";
            detail = compressed ? text.of(Text.Key.COMPRESSED) : text.of(Text.Key.PLAY);
        } else {
            title = now.bpm > 0 && now.trust > .2f ? Math.round(now.bpm) + " BPM" : text.of(Text.Key.FREE_TEMPO);
            detail = text.groove(now.groove) + (synced ? "" : " · " + text.of(Text.Key.APPROX));
        }
        paint.setTypeface(Typeface.DEFAULT_BOLD);
        paint.setColor(skin.title);
        skin.fit(paint, title, 28, getWidth());
        c.drawText(title, 0, 27 * skin.sp, paint);
        paint.setTypeface(Typeface.DEFAULT);
        paint.setColor(skin.summary);
        skin.fit(paint, detail, 14, getWidth());
        c.drawText(detail, 0, 50 * skin.sp, paint);
    }
}
