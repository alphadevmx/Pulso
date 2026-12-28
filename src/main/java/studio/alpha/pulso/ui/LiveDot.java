package studio.alpha.pulso.ui;

import android.animation.ValueAnimator;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.animation.DecelerateInterpolator;
import studio.alpha.pulso.Conductor;
import studio.alpha.pulso.dsp.Hit;
import studio.alpha.pulso.dsp.Timeline;

final class LiveDot extends View {
    private final Skin skin;
    private final Conductor conductor;
    private final int kind;
    private final String name;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private boolean on;
    private float shown;
    private ValueAnimator motion;

    LiveDot(Skin skin, Conductor conductor, int kind, String name, boolean on) {
        super(skin.context);
        this.skin = skin; this.conductor = conductor; this.kind = kind; this.name = name; this.on = on;
        shown = on ? 1 : 0;
        setContentDescription(name);
        setClickable(true);
        setFocusable(true);
    }

    boolean isOn() { return on; }

    void toggle() {
        on = !on;
        if (motion != null) motion.cancel();
        motion = ValueAnimator.ofFloat(shown, on ? 1 : 0);
        motion.setDuration(220);
        motion.setInterpolator(new DecelerateInterpolator());
        motion.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override public void onAnimationUpdate(ValueAnimator a) { shown = (Float) a.getAnimatedValue(); invalidate(); }
        });
        motion.start();
    }

    @Override protected void onMeasure(int w, int h) { setMeasuredDimension(MeasureSpec.getSize(w), (int) (88 * skin.dp + 26 * skin.sp)); }

    @Override public void setPressed(boolean pressed) { super.setPressed(pressed); invalidate(); }

    @Override protected void onDraw(Canvas c) {
        Timeline.Moment now = conductor.moment();
        paint(c, now == null ? 0 : Skin.limit(kind == Hit.KICK ? now.kick : kind == Hit.SNARE ? now.snare : now.hat));
    }

    void paint(Canvas c, float level) {
        float dp = skin.dp, x = getWidth() / 2f, y = 44 * dp, full = Math.min(40 * dp, getWidth() * .46f) * (isPressed() ? .94f : 1);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Skin.blend(skin.field, skin.fieldActive, shown));
        c.drawCircle(x, y, full, paint);
        paint.setColor(Skin.blend(skin.off, skin.accent, shown));
        c.drawCircle(x, y, full * (.26f + .70f * level), paint);
        paint.setColor(Skin.blend(skin.summary, skin.title, shown));
        paint.setTextAlign(Paint.Align.CENTER);
        skin.fit(paint, name, 15, getWidth() - 4 * dp);
        c.drawText(name, x, 88 * dp + 17 * skin.sp, paint);
    }

    @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
        super.onInitializeAccessibilityNodeInfo(info);
        info.setClassName("android.widget.Switch");
        info.setCheckable(true);
        info.setChecked(on);
    }
}
