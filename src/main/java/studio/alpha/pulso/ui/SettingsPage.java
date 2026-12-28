package studio.alpha.pulso.ui;

import static studio.alpha.pulso.ui.Text.Key.*;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import dev.amenhancer.plugin.api.PluginContext;
import dev.amenhancer.plugin.api.PluginSettingsSession;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import studio.alpha.pulso.Conductor;
import studio.alpha.pulso.Settings;
import studio.alpha.pulso.audio.Models;
import studio.alpha.pulso.dsp.Hit;
import studio.alpha.pulso.dsp.Method;
import studio.alpha.pulso.render.Scheme;
import studio.alpha.pulso.render.Style;

public final class SettingsPage implements PluginSettingsSession {
    private interface Change { void to(int value); }
    private interface Label { String of(int value); }
    private static final Label PERCENT = new Label() { @Override public String of(int v) { return v + " %"; } };

    private final Context c;
    private final PluginContext plugin;
    private final Settings settings;
    private final Skin skin;
    private final Text t;
    private final ScrollView root;
    private final LiveHeader header;
    private final List<SchemeTile> tiles = new ArrayList<>();
    private final LinearLayout advanced;
    private final View safeArea;
    private final ExecutorService disk = Executors.newSingleThreadExecutor();
    private final List<Tick> ticks = new ArrayList<>();
    private final Models models;
    private final TextView status;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final Runnable refresh = new Runnable() { @Override public void run() { report(); } };
    private boolean dirty;

    public SettingsPage(Context context, PluginContext plugin, Conductor conductor) {
        c = context; this.plugin = plugin; settings = conductor.settings; models = conductor.models;
        skin = new Skin(c);
        t = new Text(c);
        LinearLayout list = skin.column();
        list.setPadding(skin.px(12), skin.px(8), skin.px(12), skin.px(40));

        LinearLayout live = skin.card();
        live.setPadding(skin.px(16), skin.px(16), skin.px(16), skin.px(14));
        LinearLayout dots = new LinearLayout(c);
        LiveDot kick = dot(dots, conductor, Hit.KICK), snare = dot(dots, conductor, Hit.SNARE), hat = dot(dots, conductor, Hit.HAT);
        header = new LiveHeader(skin, conductor, t, kick, snare, hat);
        live.addView(header, wide());
        LinearLayout.LayoutParams under = wide();
        under.topMargin = skin.px(10);
        live.addView(dots, under);
        TextView hint = skin.text(t.of(HINT), 14, skin.summary, false);
        hint.setPadding(0, skin.px(10), 0, 0);
        live.addView(hint);
        list.addView(live, wide());

        section(list, t.of(BACKGROUND));
        LinearLayout look = skin.card();
        toggle(look, t.of(REACTIVE), t.of(REACTIVE_NOTE), settings.enabled, new Change() { @Override public void to(int v) { settings.enabled = v == 1; } });
        slider(look, t.of(INTENSITY), t.of(INTENSITY_NOTE), 0, 150, 5, 100, settings.amount, PERCENT,
            new Change() { @Override public void to(int v) { settings.amount = v; } });
        toggle(look, t.of(CALM), t.of(CALM_NOTE), settings.calm, new Change() { @Override public void to(int v) { settings.calm = v == 1; } });
        list.addView(look, wide());

        section(list, t.of(LAYOUT));
        LinearLayout layout = skin.card();
        schemes(layout);
        safeArea = toggle(layout, t.of(SAFE), t.of(SAFE_NOTE), settings.safeArea,
            new Change() { @Override public void to(int v) { settings.safeArea = v == 1; redraw(); } });
        divider(layout);
        advanced = skin.column();
        expander(layout);
        advanced.setVisibility(View.GONE);
        layout.addView(advanced, wide());
        list.addView(layout, wide());
        fillAdvanced();

        section(list, t.of(SYNC_SECTION));
        LinearLayout tune = skin.card();
        slider(tune, t.of(SYNC), t.of(SYNC_NOTE), -300, 300, 10, 0, settings.offsetMs,
            new Label() { @Override public String of(int v) { return (v > 0 ? "+" : "") + v + " ms"; } },
            new Change() { @Override public void to(int v) { settings.offsetMs = v; } });
        divider(tune);
        toggle(tune, "60 fps", t.of(FPS_NOTE), settings.smooth, new Change() { @Override public void to(int v) { settings.smooth = v == 1; } });
        toggle(tune, t.of(MOTION), t.of(MOTION_NOTE), settings.overMotion, new Change() { @Override public void to(int v) { settings.overMotion = v == 1; } });
        list.addView(tune, wide());

        section(list, t.of(DETECTION));
        LinearLayout detection = skin.card();
        method(detection, Method.BLEND, t.of(BLEND), t.of(BLEND_NOTE));
        method(detection, Method.DEEP, t.of(DEEP), t.of(DEEP_NOTE));
        method(detection, Method.LIGHT, t.of(LIGHT), t.of(LIGHT_NOTE));
        method(detection, Method.CLASSIC, t.of(CLASSIC), t.of(CLASSIC_NOTE));
        list.addView(detection, wide());
        status = skin.text("", 14, skin.summary, false);
        status.setPadding(skin.px(16), skin.px(10), skin.px(16), 0);
        list.addView(status);
        refresh.run();

        root = new ScrollView(c);
        root.setFillViewport(true);
        root.setNestedScrollingEnabled(true);
        LinearLayout centre = new LinearLayout(c) {
            @Override protected void onMeasure(int w, int h) {
                int side = Math.max(0, (MeasureSpec.getSize(w) - skin.px(640)) / 2);
                if (getPaddingLeft() != side) setPadding(side, 0, side, 0);
                super.onMeasure(w, h);
            }
        };
        centre.addView(list, wide());
        root.addView(centre, new ViewGroup.LayoutParams(-1, -2));
    }

    @Override public View getView() { return root; }
    @Override public void close() { main.removeCallbacks(refresh); header.stop(); save(); disk.shutdown(); }

    private static LinearLayout.LayoutParams wide() { return new LinearLayout.LayoutParams(-1, -2); }
    private String part(int kind) { return t.of(kind == Hit.KICK ? KICK : kind == Hit.SNARE ? SNARE : HAT); }

    private void redraw() { for (SchemeTile tile : tiles) tile.invalidate(); }

    private void section(LinearLayout parent, String value) {
        TextView v = skin.text(value, 14, skin.section, true);
        v.setPadding(skin.px(16), skin.px(22), skin.px(16), skin.px(7));
        v.setAccessibilityHeading(true);
        parent.addView(v);
    }

    private void divider(LinearLayout parent) {
        View v = new View(c);
        v.setBackgroundColor(skin.divider);
        LinearLayout.LayoutParams at = new LinearLayout.LayoutParams(-1, Math.max(1, skin.px(.7f)));
        at.leftMargin = at.rightMargin = skin.px(16);
        parent.addView(v, at);
    }

    private LiveDot dot(LinearLayout parent, Conductor conductor, final int kind) {
        final LiveDot v = new LiveDot(skin, conductor, kind, part(kind), settings.shown[kind]);
        v.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View b) {
                v.toggle();
                settings.shown[kind] = v.isOn();
                redraw();
                Skin.tick(b);
                commit();
            }
        });
        parent.addView(v, new LinearLayout.LayoutParams(0, -2, 1));
        return v;
    }

    private void schemes(LinearLayout parent) {
        String[] names = { t.of(BLURRED), t.of(PILLS), t.of(FREE) };
        LinearLayout row = new LinearLayout(c);
        row.setPadding(skin.px(10), skin.px(16), skin.px(10), skin.px(10));
        for (int i = 0; i < names.length; i++) {
            final SchemeTile tile = new SchemeTile(skin, settings, Scheme.values()[i], names[i], settings.scheme == Scheme.values()[i]);
            tile.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    settings.scheme = tile.scheme;
                    for (SchemeTile other : tiles) other.choose(other == tile);
                    fillAdvanced();
                    Skin.tick(v);
                    commit();
                }
            });
            tiles.add(tile);
            row.addView(tile, new LinearLayout.LayoutParams(0, -2, 1));
        }
        parent.addView(row, wide());
    }

    private void expander(LinearLayout parent) {
        final Chevron arrow = new Chevron(skin);
        LinearLayout row = new LinearLayout(c) {
            @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
                super.onInitializeAccessibilityNodeInfo(info);
                info.addAction(advanced.getVisibility() == View.VISIBLE ? AccessibilityNodeInfo.AccessibilityAction.ACTION_COLLAPSE
                    : AccessibilityNodeInfo.AccessibilityAction.ACTION_EXPAND);
            }
        };
        words(row, t.of(ADVANCED), t.of(ADVANCED_NOTE), arrow);
        row.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                boolean show = advanced.getVisibility() != View.VISIBLE;
                advanced.setVisibility(show ? View.VISIBLE : View.GONE);
                arrow.open(show);
                Skin.tick(v);
            }
        });
        parent.addView(row, wide());
    }

    private void fillAdvanced() {
        final Scheme scheme = settings.scheme;
        safeArea.setVisibility(scheme == Scheme.PILLS ? View.VISIBLE : View.GONE);
        advanced.removeAllViews();
        for (int k = 0; k < Hit.DRUMS; k++) {
            final int kind = k;
            TextView name = skin.text(part(kind), 14, skin.section, true);
            name.setPadding(skin.px(16), skin.px(12), skin.px(16), 0);
            name.setAccessibilityHeading(true);
            advanced.addView(name);
            slider(advanced, t.of(SIZE), null, Style.MIN_SIZE, Style.MAX_SIZE, 5, Settings.usualSize(scheme, kind), settings.size(scheme, kind), PERCENT,
                new Change() { @Override public void to(int v) { settings.size(scheme, kind, v); redraw(); } });
            slider(advanced, t.of(BLUR), null, 0, 100, 5, Settings.usualBlur(scheme, kind), settings.blur(scheme, kind), PERCENT,
                new Change() { @Override public void to(int v) { settings.blur(scheme, kind, v); redraw(); } });
        }
        TextView reset = skin.text(t.of(RESET), 16, skin.accent, false);
        reset.setGravity(Gravity.CENTER);
        reset.setMinimumHeight(skin.px(52));
        reset.setPadding(skin.px(16), skin.px(14), skin.px(16), skin.px(14));
        reset.setBackground(skin.press());
        reset.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                settings.reset(scheme);
                Skin.tick(v);
                fillAdvanced();
                redraw();
                commit();
            }
        });
        advanced.addView(reset, wide());
    }

    private void method(LinearLayout parent, final Method method, String title, String summary) {
        final Tick tick = new Tick(skin, settings.method == method);
        ticks.add(tick);
        LinearLayout row = new LinearLayout(c) {
            @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
                super.onInitializeAccessibilityNodeInfo(info);
                info.setClassName("android.widget.RadioButton");
                info.setCheckable(true);
                info.setChecked(tick.isOn());
            }
        };
        words(row, title, summary, tick);
        row.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                settings.method = method;
                models.choose(method);
                for (Tick other : ticks) other.set(other == tick);
                Skin.tick(v);
                commit();
            }
        });
        parent.addView(row, wide());
    }

    private void report() {
        String line = models.isSlow() ? t.of(SLOW) : models.lead() > 0 ? t.of(LEAD, Math.round(models.lead() * 100) * 10 + " ms") : "";
        if (!line.contentEquals(status.getText())) status.setText(line);
        main.postDelayed(refresh, 1000);
    }

    private void words(LinearLayout row, String title, String summary, View end) {
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(skin.px(64));
        row.setPadding(skin.px(16), skin.px(14), skin.px(16), skin.px(14));
        row.setBackground(skin.press());
        LinearLayout words = skin.column();
        words.addView(skin.text(title, 17, skin.title, false));
        words.addView(skin.text(summary, 14, skin.summary, false));
        row.addView(words, new LinearLayout.LayoutParams(0, -2, 1));
        LinearLayout.LayoutParams at = new LinearLayout.LayoutParams(-2, -2);
        at.leftMargin = skin.px(12);
        row.addView(end, at);
    }

    private View toggle(LinearLayout parent, String title, String summary, boolean value, final Change change) {
        final PillSwitch control = new PillSwitch(skin, value);
        LinearLayout row = new LinearLayout(c) {
            @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
                super.onInitializeAccessibilityNodeInfo(info);
                info.setClassName("android.widget.Switch");
                info.setCheckable(true);
                info.setChecked(control.isChecked());
            }
        };
        words(row, title, summary, control);
        row.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                control.setChecked(!control.isChecked());
                change.to(control.isChecked() ? 1 : 0);
                Skin.tick(v);
                commit();
            }
        });
        parent.addView(row, wide());
        return row;
    }

    private void slider(LinearLayout parent, String title, String note, final int min, final int max, final int step, final int usual, int value,
        final Label format, final Change change) {
        LinearLayout box = skin.column();
        box.setPadding(skin.px(16), skin.px(note == null ? 8 : 14), skin.px(16), skin.px(note == null ? 4 : 14));
        final int[] now = { value };
        final PillSlider[] bar = new PillSlider[1];
        final Stepper[] field = new Stepper[1];
        field[0] = new Stepper(skin, t.of(LOWER, title), t.of(RAISE, title), t.of(RESTORE, title), new Stepper.Listener() {
            @Override public void step(int direction) {
                now[0] = direction == 0 ? usual : Math.max(min, Math.min(max, now[0] + direction * step));
                bar[0].show(now[0]);
                field[0].show(format.of(now[0]), now[0] == usual);
                change.to(now[0]);
                commit();
            }
        });
        field[0].show(format.of(value), value == usual);
        bar[0] = new PillSlider(skin, title, min, max, step, usual, value, new PillSlider.Listener() {
            @Override public void moved(int v, boolean finished) {
                now[0] = v;
                field[0].show(format.of(v), v == usual);
                change.to(v);
                dirty = true;
                if (finished) save();
            }
        });
        LinearLayout head = new LinearLayout(c);
        head.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout words = skin.column();
        words.addView(skin.text(title, note == null ? 16 : 17, skin.title, false));
        if (note != null) words.addView(skin.text(note, 14, skin.summary, false));
        head.addView(words, new LinearLayout.LayoutParams(0, -2, 1));
        LinearLayout.LayoutParams right = new LinearLayout.LayoutParams(-2, -2);
        right.leftMargin = skin.px(12);
        head.addView(field[0], right);
        box.addView(head, wide());
        LinearLayout.LayoutParams at = wide();
        at.topMargin = skin.px(note == null ? 0 : 4);
        box.addView(bar[0], at);
        if (note != null) {
            LinearLayout ends = new LinearLayout(c);
            ends.addView(skin.text(format.of(min), 14, skin.summary, false), new LinearLayout.LayoutParams(0, -2, 1));
            ends.addView(skin.text(format.of(max), 14, skin.summary, false));
            box.addView(ends, wide());
        }
        parent.addView(box, wide());
    }

    private void commit() {
        dirty = true;
        save();
    }

    private void save() {
        if (!dirty || disk.isShutdown()) return;
        dirty = false;
        final Properties values = settings.snapshot();
        disk.execute(new Runnable() { @Override public void run() {
            try { settings.write(values); } catch (IOException error) { plugin.log("Settings were not saved", error); }
        } });
    }
}
