package studio.alpha.pulso.render;

import studio.alpha.pulso.dsp.Hit;

public enum Scheme {
    HALO,
    PILLS,
    FREE;

    static final int CIRCLE = 0, HALO_SHAPE = 1, PILL = 2;
    public static final float PILL_LONG = .130f, PILL_THICK = .0296f, PILL_GAP = .0334f;
    private static final double GOLDEN = .6180339887498949;

    int shape(int kind) { return this == FREE || kind == Hit.HAT ? CIRCLE : kind == Hit.SNARE && this == PILLS ? PILL : HALO_SHAPE; }

    public void place(int kind, int n, float ratio, float scale, float[] out) {
        float g = (float) (n * GOLDEN % 1), h = (float) (n * .7548776662 % 1);
        if (this == FREE) {
            if (kind == Hit.KICK) { out[0] = (g - .5f) * 1.1f; out[1] = .15f + .6f * h; out[2] = .95f; }
            else if (kind == Hit.SNARE) { out[0] = (h - .5f) * 1.5f; out[1] = -.75f + .7f * g; out[2] = .62f; }
            else { out[0] = (g - .5f) * 1.8f; out[1] = (h - .5f) * 1.7f; out[2] = .17f + .08f * h; }
        } else if (kind == Hit.KICK) {
            out[0] = out[1] = 0;
            out[2] = this == HALO ? 1.28f : 1.89f;
        } else if (kind == Hit.SNARE) {
            out[0] = 0;
            if (this == HALO) { out[1] = 1 + .43f * scale / ratio; out[2] = .98f; }
            else { out[1] = 1 - (PILL_GAP + PILL_THICK * scale) / ratio; out[2] = 1; }
        } else {
            double a = 2 * Math.PI * g;
            out[0] = .74f * (float) Math.cos(a); out[1] = .60f * (float) Math.sin(a); out[2] = .15f + .07f * h;
        }
        out[2] *= scale;
    }
}
