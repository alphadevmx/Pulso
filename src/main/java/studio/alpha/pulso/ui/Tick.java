package studio.alpha.pulso.ui;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;

final class Tick extends View {
    private final Skin skin;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private boolean on;

    Tick(Skin skin, boolean on) {
        super(skin.context);
        this.skin = skin; this.on = on;
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    boolean isOn() { return on; }
    void set(boolean value) { on = value; invalidate(); }

    @Override protected void onMeasure(int w, int h) { setMeasuredDimension(skin.px(24), skin.px(24)); }

    @Override protected void onDraw(Canvas c) {
        if (!on) return;
        float dp = skin.dp;
        path.reset();
        path.moveTo(5 * dp, 12.5f * dp);
        path.lineTo(10 * dp, 17.5f * dp);
        path.lineTo(19.5f * dp, 7 * dp);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(2.4f * dp);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setColor(skin.accent);
        c.drawPath(path, paint);
    }
}
