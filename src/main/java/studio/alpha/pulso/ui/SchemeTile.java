package studio.alpha.pulso.ui;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;
import java.util.Arrays;
import studio.alpha.pulso.Settings;
import studio.alpha.pulso.dsp.Hit;
import studio.alpha.pulso.render.Scheme;

final class SchemeTile extends View {
    private static final float[] STOPS = { 0, .25f, .5f, .75f, 1 }, FALL = { 1, .84f, .5f, .16f, 0 };
    private final Skin skin;
    private final Settings settings;
    final Scheme scheme;
    private final String name;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path screen = new Path();
    private final RectF bounds = new RectF();
    private final float[] place = new float[3], corners = new float[8];
    private boolean selected;

    SchemeTile(Skin skin, Settings settings, Scheme scheme, String name, boolean selected) {
        super(skin.context);
        this.skin = skin; this.settings = settings; this.scheme = scheme; this.name = name; this.selected = selected;
        setContentDescription(name);
        setClickable(true);
        setFocusable(true);
    }

    void choose(boolean value) { selected = value; invalidate(); }

    @Override protected void onMeasure(int w, int h) { setMeasuredDimension(MeasureSpec.getSize(w), (int) (150 * skin.dp + 26 * skin.sp)); }

    @Override public void setPressed(boolean p) { super.setPressed(p); invalidate(); }

    @Override protected void onDraw(Canvas c) {
        float dp = skin.dp, x = getWidth() / 2f, h = 140 * dp, w = 66 * dp, top = 5 * dp, y = top + h / 2, r = 13 * dp;
        bounds.set(x - w / 2, top, x + w / 2, top + h);
        Arrays.fill(corners, r);
        screen.reset();
        screen.addRoundRect(bounds, corners, Path.Direction.CW);
        c.save();
        c.clipPath(screen);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xFF07090D);
        c.drawRoundRect(x - w / 2, top, x + w / 2, top + h, 0, 0, paint);
        float u = w / 2, ratio = h / w;
        int light = selected ? skin.accentSoft : 0xFFC4C4C4;
        for (int kind = 0; kind < Hit.DRUMS; kind++) {
            if (!settings.shown[kind]) continue;
            float scale = settings.size(scheme, kind) * .01f, blur = settings.blur(scheme, kind) * .01f;
            for (int n = 0, count = kind == Hit.HAT ? 5 : scheme == Scheme.FREE ? 2 : 1; n < count; n++) {
                scheme.place(kind, n, ratio, scale, place);
                float cx = x + place[0] * u, away = place[1] * h / 2, size = place[2] * u;
                if (scheme == Scheme.FREE || kind == Hit.HAT) {
                    float power = kind == Hit.KICK ? .85f : kind == Hit.SNARE ? .6f : .7f;
                    glow(c, cx, y + away, size * (1 + .45f * blur), light, power, (1 - blur) / (1 + .45f * blur));
                    continue;
                }
                for (int end = kind == Hit.KICK ? 1 : -1; end <= 1; end += 2) {
                    if (scheme == Scheme.PILLS && kind == Hit.SNARE) {
                        float inset = settings.safeArea ? 7 * dp : 0;
                        pill(c, cx, y + end * (away - inset), Scheme.PILL_LONG * u * scale, Scheme.PILL_THICK * u * scale, blur);
                    } else glow(c, cx, y + end * away, size * (.5f + .5f * blur), light, .95f, (1 - blur) / (1 + blur));
                }
            }
        }
        c.restore();
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth((selected ? 2.5f : 1) * dp);
        paint.setColor(selected ? skin.accent : isPressed() ? skin.summary : skin.divider);
        float out = selected ? 3.5f * dp : 0;
        c.drawRoundRect(x - w / 2 - out, top - out, x + w / 2 + out, top + h + out, r + out, r + out, paint);
        paint.setStyle(Paint.Style.FILL);

        paint.setColor(selected ? skin.accent : skin.title);
        paint.setTextAlign(Paint.Align.CENTER);
        skin.fit(paint, name, 15, getWidth() - 4 * dp);
        c.drawText(name, x, 150 * dp + 17 * skin.sp, paint);
    }

    private void pill(Canvas c, float x, float y, float a, float b, float blur) {
        int layers = blur < .05f ? 1 : 6;
        for (int i = 0; i < layers; i++) {
            float spread = layers == 1 ? 0 : blur * b * 2.4f * (i / (layers - 1f) * 1.6f - .6f), tall = Math.max(b + spread, .2f * b);
            paint.setColor(Skin.alpha(0xFFFFFFFF, layers == 1 ? 1 : .30f));
            c.drawRoundRect(x - a - spread, y - tall, x + a + spread, y + tall, tall, tall, paint);
        }
    }

    private void glow(Canvas c, float x, float y, float radius, int color, float power, float solid) {
        int[] colors = new int[STOPS.length];
        float[] at = new float[STOPS.length];
        solid = Math.min(.995f, solid);
        for (int i = 0; i < at.length; i++) {
            colors[i] = Skin.alpha(color, FALL[i] * power);
            at[i] = i == 0 ? 0 : solid + (1 - solid) * STOPS[i];
        }
        paint.setShader(new RadialGradient(x, y, radius, colors, at, Shader.TileMode.CLAMP));
        paint.setColor(0xFFFFFFFF);
        c.drawCircle(x, y, radius, paint);
        paint.setShader(null);
    }

    @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
        super.onInitializeAccessibilityNodeInfo(info);
        info.setClassName("android.widget.RadioButton");
        info.setCheckable(true);
        info.setChecked(selected);
    }
}
