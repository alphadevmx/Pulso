package studio.alpha.pulso.ui;

import android.content.Context;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

final class Skin {
    final Context context;
    final float dp, sp;
    final int accent, accentSoft, card, title, summary, section, off, track, field, fieldActive, divider;

    Skin(Context c) {
        context = c;
        Configuration now = c.getResources().getConfiguration();
        dp = c.getResources().getDisplayMetrics().density;
        sp = dp * now.fontScale;
        boolean dark = (now.uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        accent = dark ? 0xFF277AF7 : 0xFF3482FF;
        accentSoft = dark ? 0xFF5FA9FE : 0xFF8CBAFF;
        card = dark ? 0xFF242424 : 0xFFFFFFFF;
        title = dark ? 0xFFEBEBEB : 0xFF000000;
        summary = dark ? 0xFF939393 : 0xFF737373;
        section = dark ? 0xFF797F99 : 0xFF6B7285;
        off = dark ? 0xFF505050 : 0xFFDCDCDC;
        track = dark ? 0xFF454545 : 0xFFE6E6E6;
        field = dark ? 0xFF434343 : 0xFFF0F0F0;
        fieldActive = dark ? 0xFF404B5D : 0xFFDCE9FF;
        divider = dark ? 0xFF393939 : 0xFFE6E6E6;
    }

    int px(float v) { return Math.round(v * dp); }
    static float limit(float v) { return v < 0 ? 0 : Math.min(v, 1); }
    static int alpha(int color, float a) { return color & 0xFFFFFF | Math.round((color >>> 24) * a) << 24; }
    static int blend(int from, int to, float t) {
        int r = 0;
        for (int s = 0; s < 32; s += 8) { int a = from >>> s & 255, b = to >>> s & 255; r |= Math.round(a + (b - a) * t) << s; }
        return r;
    }
    static void tick(View v) { v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK); }

    TextView text(String value, float size, int color, boolean bold) {
        TextView v = new TextView(context);
        v.setText(value);
        v.setTextSize(size);
        v.setTextColor(color);
        if (bold) v.setTypeface(Typeface.DEFAULT_BOLD);
        return v;
    }

    void fit(Paint paint, String value, float size, float room) {
        paint.setTextSize(size * sp);
        float wide = paint.measureText(value);
        if (wide > room) paint.setTextSize(size * sp * room / wide);
    }

    LinearLayout column() { LinearLayout v = new LinearLayout(context); v.setOrientation(LinearLayout.VERTICAL); return v; }

    LinearLayout card() {
        LinearLayout v = column();
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(card);
        shape.setCornerRadius(16 * dp);
        v.setBackground(shape);
        v.setClipToOutline(true);
        return v;
    }

    Drawable press() { return new RippleDrawable(ColorStateList.valueOf(alpha(title, .10f)), null, new ColorDrawable(0xFFFFFFFF)); }
}
