package studio.alpha.pulso.ui;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.accessibility.AccessibilityNodeInfo;

final class PillSlider extends View {
    interface Listener { void moved(int value, boolean finished); }
    private final Skin skin;
    private final int min, max, step, usual;
    private final Listener listener;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private int value;
    private float downX, downY, press;
    private boolean dragging;

    PillSlider(Skin skin, String name, int min, int max, int step, int usual, int value, Listener listener) {
        super(skin.context);
        this.skin = skin; this.usual = usual; this.min = min; this.max = max; this.step = step; this.value = value; this.listener = listener;
        setContentDescription(name);
        setFocusable(true);
        setClickable(true);
    }

    @Override protected void onMeasure(int w, int h) { setMeasuredDimension(MeasureSpec.getSize(w), skin.px(44)); }

    private float inset() { return 14 * skin.dp; }
    private float place(int v) { return inset() + (getWidth() - 2 * inset()) * (v - min) / (float) (max - min); }
    private float handle() { return place(value); }

    void show(int v) { value = v; invalidate(); }

    @Override protected void onDraw(Canvas c) {
        float dp = skin.dp, y = getHeight() / 2f, h = 14 * dp, x = handle(), dot = place(usual);
        paint.setColor(skin.track);
        c.drawRoundRect(0, y - h, getWidth(), y + h, h, h, paint);
        paint.setColor(skin.accent);
        c.drawRoundRect(0, y - h, x + h, y + h, h, h, paint);
        paint.setColor(dot < x ? skin.accentSoft : skin.summary);
        if (Math.abs(dot - x) > 10 * dp) c.drawCircle(dot, y, 4 * dp, paint);
        paint.setColor(0xFFFFFFFF);
        c.drawCircle(x, y, (10 + press) * dp, paint);
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downX = e.getX(); downY = e.getY();
                if (Math.abs(downX - handle()) < skin.px(22)) drag();
                return true;
            case MotionEvent.ACTION_MOVE:
                if (!dragging && Math.abs(e.getX() - downX) > ViewConfiguration.get(getContext()).getScaledTouchSlop()
                    && Math.abs(e.getX() - downX) > Math.abs(e.getY() - downY)) drag();
                if (dragging) set(at(e.getX()), false);
                return true;
            case MotionEvent.ACTION_UP:
                set(at(e.getX()), true);
                release();
                return true;
            case MotionEvent.ACTION_CANCEL:
                if (dragging) listener.moved(value, true);
                release();
                return true;
            default: return super.onTouchEvent(e);
        }
    }

    private void drag() { dragging = true; press = 1; getParent().requestDisallowInterceptTouchEvent(true); invalidate(); }
    private void release() { dragging = false; press = 0; invalidate(); }

    private int at(float x) {
        float t = Skin.limit((x - inset()) / Math.max(1, getWidth() - 2 * inset()));
        return min + Math.round(t * (max - min) / step) * step;
    }

    private void set(int v, boolean finished) {
        v = Math.max(min, Math.min(max, v));
        boolean changed = v != value;
        value = v;
        if (changed) { if (v == usual || v == min || v == max) Skin.tick(this); invalidate(); }
        if (changed || finished) listener.moved(v, finished);
    }

    @Override public boolean onKeyDown(int code, KeyEvent event) {
        if (code != KeyEvent.KEYCODE_DPAD_LEFT && code != KeyEvent.KEYCODE_DPAD_RIGHT) return super.onKeyDown(code, event);
        set(value + (code == KeyEvent.KEYCODE_DPAD_RIGHT ? step : -step), true);
        return true;
    }

    @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
        super.onInitializeAccessibilityNodeInfo(info);
        info.setClassName("android.widget.SeekBar");
        info.setRangeInfo(AccessibilityNodeInfo.RangeInfo.obtain(AccessibilityNodeInfo.RangeInfo.RANGE_TYPE_INT, min, max, value));
        info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_FORWARD);
        info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_BACKWARD);
        info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SET_PROGRESS);
    }

    @Override public boolean performAccessibilityAction(int action, Bundle args) {
        if (action == AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_FORWARD.getId()) { set(value + step, true); return true; }
        if (action == AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_BACKWARD.getId()) { set(value - step, true); return true; }
        if (action == AccessibilityNodeInfo.AccessibilityAction.ACTION_SET_PROGRESS.getId() && args != null) {
            float v = args.getFloat(AccessibilityNodeInfo.ACTION_ARGUMENT_PROGRESS_VALUE, value);
            set(min + Math.round((v - min) / step) * step, true);
            return true;
        }
        return super.performAccessibilityAction(action, args);
    }
}
