package studio.alpha.pulso.dsp;

final class Curve {
    private Curve() {}
    private static final int STEPS = 128, REACH = 10;
    private static final float[] TABLE = new float[2 * REACH * STEPS + 2];

    static {
        for (int i = 0; i < TABLE.length; i++) TABLE[i] = (float) (1 / (1 + Math.exp(REACH - i / (double) STEPS)));
    }

    static float sigmoid(float v) {
        if (v <= -REACH) return 0;
        if (v >= REACH) return 1;
        float at = (v + REACH) * STEPS;
        int i = (int) at;
        return TABLE[i] + (TABLE[i + 1] - TABLE[i]) * (at - i);
    }
}
