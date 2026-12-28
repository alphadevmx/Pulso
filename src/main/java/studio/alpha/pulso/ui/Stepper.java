package studio.alpha.pulso.ui;

import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

final class Stepper extends LinearLayout {
    interface Listener { void step(int direction); }
    private final Skin skin;
    private final TextView value;

    Stepper(Skin skin, String less, String more, String reset, final Listener listener) {
        super(skin.context);
        this.skin = skin;
        setGravity(Gravity.CENTER_VERTICAL);
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(skin.field);
        shape.setCornerRadius(10 * skin.dp);
        setBackground(shape);
        setClipToOutline(true);
        button("\u2212", less, -1, listener);
        value = skin.text("", 15, skin.summary, false);
        value.setGravity(Gravity.CENTER);
        value.setMinWidth(skin.px(64));
        value.setPadding(skin.px(8), 0, skin.px(8), 0);
        value.setContentDescription(reset);
        value.setOnClickListener(new OnClickListener() { @Override public void onClick(View v) { listener.step(0); Skin.tick(v); } });
        addView(value, new LayoutParams(-2, skin.px(34)));
        button("+", more, 1, listener);
    }

    private void button(String sign, String name, final int direction, final Listener listener) {
        TextView v = skin.text(sign, 18, skin.title, false);
        v.setGravity(Gravity.CENTER);
        v.setContentDescription(name);
        v.setBackground(skin.press());
        v.setOnClickListener(new OnClickListener() { @Override public void onClick(View b) { listener.step(direction); Skin.tick(b); } });
        addView(v, new LayoutParams(skin.px(34), skin.px(34)));
    }

    void show(String text, boolean usual) {
        value.setText(text);
        value.setTextColor(usual ? skin.summary : skin.accent);
        value.setTypeface(usual ? Typeface.DEFAULT : Typeface.DEFAULT_BOLD);
        value.setBackgroundColor(usual ? 0 : skin.fieldActive);
    }
}
