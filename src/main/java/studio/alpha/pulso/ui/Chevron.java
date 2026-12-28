package studio.alpha.pulso.ui;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;

final class Chevron extends View {
    private final Skin skin;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private boolean open;

    Chevron(Skin skin) {
        super(skin.context);
        this.skin = skin;
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    void open(boolean value) { open = value; invalidate(); }

    @Override protected void onMeasure(int w, int h) { setMeasuredDimension(skin.px(20), skin.px(20)); }

    @Override protected void onDraw(Canvas c) {
        float dp = skin.dp, tip = open ? -3 * dp : 3 * dp, x = 10 * dp;
        path.reset();
        path.moveTo(x - 6 * dp, x - tip);
        path.lineTo(x, x + tip);
        path.lineTo(x + 6 * dp, x - tip);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(2 * dp);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setColor(skin.summary);
        c.drawPath(path, paint);
    }
}
