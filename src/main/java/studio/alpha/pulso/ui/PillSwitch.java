package studio.alpha.pulso.ui;

import android.animation.ValueAnimator;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

final class PillSwitch extends View {
    private final Skin skin;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private boolean checked;
    private float at;
    private ValueAnimator motion;

    PillSwitch(Skin skin, boolean checked) {
        super(skin.context);
        this.skin = skin; this.checked = checked;
        at = checked ? 1 : 0;
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    boolean isChecked() { return checked; }

    void setChecked(boolean value) {
        if (checked == value) return;
        checked = value;
        if (motion != null) motion.cancel();
        motion = ValueAnimator.ofFloat(at, value ? 1 : 0);
        motion.setDuration(220);
        motion.setInterpolator(new DecelerateInterpolator(1.6f));
        motion.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override public void onAnimationUpdate(ValueAnimator a) { at = (Float) a.getAnimatedValue(); invalidate(); }
        });
        motion.start();
    }

    @Override protected void onMeasure(int w, int h) { setMeasuredDimension(skin.px(49), skin.px(28)); }

    @Override protected void onDraw(Canvas c) {
        float dp = skin.dp, h = 28 * dp;
        paint.setColor(Skin.blend(skin.off, skin.accent, at));
        c.drawRoundRect(0, 0, 49 * dp, h, h / 2, h / 2, paint);
        paint.setColor(0xFFFFFFFF);
        c.drawCircle((14 + 21 * at) * dp, h / 2, 10 * dp, paint);
    }
}
