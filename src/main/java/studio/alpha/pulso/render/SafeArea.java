package studio.alpha.pulso.render;

import android.graphics.Insets;
import android.view.View;
import android.view.WindowInsets;
import android.view.inspector.WindowInspector;

final class SafeArea {
    private SafeArea() {}
    private static final int[] at = new int[2];

    static void read(View v, float[] out) {
        out[0] = out[1] = 0;
        View root = v.getRootView();
        WindowInsets insets = v.getRootWindowInsets();
        if (insets == null || root == null || root.getHeight() == 0) return;
        Insets bars = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
        v.getLocationInWindow(at);
        int w = v.getWidth(), h = v.getHeight();
        if (h >= w) {
            out[0] = Math.max(0, bars.top - Math.max(0, at[1])) / (float) h;
            out[1] = Math.max(0, bars.bottom - Math.max(0, root.getHeight() - at[1] - h)) / (float) h;
        } else {
            out[0] = Math.max(0, bars.left - Math.max(0, at[0])) / (float) w;
            out[1] = Math.max(0, bars.right - Math.max(0, root.getWidth() - at[0] - w)) / (float) w;
        }
    }

    static void readWindow(float[] out) {
        View best = null;
        for (View root : WindowInspector.getGlobalWindowViews()) {
            if (root.getWindowVisibility() == View.VISIBLE && (best == null || root.getHeight() > best.getHeight())) best = root;
        }
        out[0] = out[1] = 0;
        if (best != null) read(best, out);
    }
}
