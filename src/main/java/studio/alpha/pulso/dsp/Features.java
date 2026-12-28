package studio.alpha.pulso.dsp;

public final class Features {
    public static final int LONG_BANDS = 44, SHORT_BANDS = 14, COUNT = LONG_BANDS + 2 * SHORT_BANDS;
    private static final int SHORT = 512;
    private final Fft fft = new Fft(SHORT);
    private final float[] window = new float[SHORT], piece = new float[SHORT], mags = new float[SHORT / 2];
    private final int[] longEdges, shortEdges;

    Features(float sampleRate, int longSize) {
        for (int i = 0; i < SHORT; i++) window[i] = (float) (.5 - .5 * Math.cos(2 * Math.PI * i / SHORT));
        longEdges = edges(LONG_BANDS, 30, 16000, sampleRate / longSize, longSize / 2);
        shortEdges = edges(SHORT_BANDS, 120, 16000, sampleRate / SHORT, SHORT / 2);
    }

    private static int[] edges(int bands, double lo, double hi, double bin, int limit) {
        int[] e = new int[bands + 1];
        for (int i = 0; i <= bands; i++) {
            int at = (int) Math.round(lo * Math.pow(hi / lo, i / (double) bands) / bin);
            e[i] = Math.min(limit - bands + i, Math.max(i == 0 ? 1 : e[i - 1] + 1, at));
        }
        return e;
    }

    void compute(float[] frame, float[] longMags, float gain, float[] out) {
        bands(longMags, longEdges, LONG_BANDS, gain * 1.6f, out, 0);
        int centre = frame.length / 2;
        for (int part = 0; part < 2; part++) {
            int from = centre - SHORT / 2 + (part == 0 ? -128 : 128);
            for (int i = 0; i < SHORT; i++) piece[i] = frame[from + i] * window[i];
            fft.magnitudes(piece, mags);
            bands(mags, shortEdges, SHORT_BANDS, gain * 1.6f, out, LONG_BANDS + part * SHORT_BANDS);
        }
    }

    private static void bands(float[] mags, int[] edge, int count, float gain, float[] out, int at) {
        for (int b = 0; b < count; b++) {
            float s = 0;
            for (int k = edge[b]; k < edge[b + 1]; k++) s += mags[k] * mags[k];
            out[at + b] = (float) Math.log1p(Math.sqrt(s) * gain * (1 + 2.5f * b / count)) * .4f;
        }
    }
}
