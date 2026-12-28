package studio.alpha.pulso.dsp;

import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;

public final class Deep {
    static final int RATE = 100, SETTLE = 6;
    private static final int BANDS = 84, UNITS = 60, GATES = 3 * UNITS, LAYERS = 3, HEARD = 4, KEEP = 256;
    private static final int[] IN = { 1, 32, 32, 64 }, OUT = { 32, 32, 64, 64 }, WIDTH = { 84, 84, 28, 28 };
    private static final int POOLED = 10, FLAT = POOLED * 64, MARGIN = 4;
    private static final int MOST = 12, BLOCK = 4;
    private static final double SOURCE_RATE = 44100, SOURCE_SIZE = 2048;
    private static final float LEVEL = .13f, LIFT = .8f;

    public static final class Weights {
        private static final int MAGIC = 0x50554C44;
        final float[][] kernel = new float[4][], bias = new float[4][], scale = new float[4][], shift = new float[4][];
        final float[][][] input = new float[LAYERS][2][], state = new float[LAYERS][2][];
        final float[][][] inputBias = new float[LAYERS][2][], stateBias = new float[LAYERS][2][];
        final float[] out, outBias;

        public Weights(InputStream raw) throws IOException {
            DataInputStream d = new DataInputStream(raw);
            if (d.readInt() != MAGIC) throw new IOException("Unexpected model");
            for (int i = 0; i < 4; i++) {
                kernel[i] = Ear.read(d, OUT[i] * IN[i] * 9);
                bias[i] = Ear.read(d, OUT[i]); scale[i] = Ear.read(d, OUT[i]); shift[i] = Ear.read(d, OUT[i]);
            }
            for (int l = 0; l < LAYERS; l++) for (int s = 0; s < 2; s++) {
                input[l][s] = Ear.read(d, (l == 0 ? FLAT : 2 * UNITS) * GATES);
                state[l][s] = Ear.read(d, UNITS * GATES);
                inputBias[l][s] = Ear.read(d, GATES); stateBias[l][s] = Ear.read(d, GATES);
            }
            out = Ear.read(d, 2 * UNITS * HEARD); outBias = Ear.read(d, HEARD);
        }
    }

    private final Weights w;
    private final long base;
    private final double hop;
    private final int size;
    private final Fft fft;
    private final float[] ring, window, padded, mags, spectrum = new float[1024];
    private final int[] low, high;
    private final float[][] filter;
    private final double binStep;
    private final float magnitude;
    private long fed;
    private int frame;

    private final float[][][] past = new float[4][3][];
    private final float[] flat = new float[FLAT], last = new float[32 * 84];

    private final float[][][] first = new float[2][MOST + BLOCK + 1][GATES];
    private final float[][] h = new float[LAYERS][UNITS];
    private final float[][] below = new float[MOST + BLOCK + 1][2 * UNITS], above = new float[MOST + BLOCK + 1][2 * UNITS];
    private final float[] gates = new float[GATES], memory = new float[GATES], cell = new float[UNITS], answer = new float[HEARD];
    private int waiting;

    private final float[][] logit = new float[Hit.DRUMS][KEEP];
    private final float[] ahead = new float[KEEP];
    private int done;
    private volatile int budget = 10;

    Deep(Weights weights, float sampleRate, long base) {
        w = weights;
        this.base = base;
        hop = sampleRate / (double) RATE;
        size = (int) Math.round(SOURCE_SIZE * sampleRate / SOURCE_RATE);
        int length = size <= 2048 ? 2048 : 4096;
        if (size > length) throw new IllegalArgumentException("Sample rate " + sampleRate);
        fft = new Fft(length);
        ring = new float[8192];
        padded = new float[length];
        mags = new float[length / 2];
        window = new float[size];
        for (int i = 0; i < size; i++) window[i] = (float) (.5 - .5 * Math.cos(2 * Math.PI * i / (size - 1)));
        magnitude = (float) (length / 2 * SOURCE_SIZE / size);
        binStep = SOURCE_RATE / SOURCE_SIZE * length / sampleRate;
        for (int i = 0; i < 4; i++) for (int t = 0; t < 3; t++) past[i][t] = new float[IN[i] * (WIDTH[i] + 2)];

        int[] edge = edges();
        low = new int[BANDS]; high = new int[BANDS]; filter = new float[BANDS][];
        for (int b = 0; b < BANDS; b++) {
            int a = edge[b], c = edge[b + 1], e = edge[b + 2];
            low[b] = a; high[b] = Math.max(a + 1, e);
            float[] f = filter[b] = new float[high[b] - a];
            float sum = 0;
            for (int k = a; k < high[b]; k++) sum += f[k - a] = e - a < 2 ? 1 : k < c ? (k - a) / (float) (c - a) : (e - k) / (float) (e - c);
            for (int k = 0; k < f.length; k++) f[k] /= sum;
        }
    }

    private static int[] edges() {
        int[] edge = new int[BANDS + 2];
        int n = 0;
        for (int i = 0; n < edge.length; i++) {
            int bin = Math.min(1023, (int) Math.ceil(20 * Math.pow(2, i / 12.0) / (SOURCE_RATE / SOURCE_SIZE) - .5));
            if (n == 0 || bin > edge[n - 1]) edge[n++] = bin;
        }
        return edge;
    }

    void lead(float seconds) { budget = Math.round((seconds - .216f) * RATE); }

    void push(float[] samples, int offset, int count, float loudness) {
        while (count > 0) {
            int at = (int) (fed & ring.length - 1), n = Math.min(count, Math.min(441, ring.length - at));
            System.arraycopy(samples, offset, ring, at, n);
            fed += n; offset += n; count -= n;
            while (Math.round(frame * hop) + size / 2 <= fed) {
                spectrum(Math.round(frame * hop) - size / 2, LEVEL / Math.max(loudness, .004f));
                frame++;
            }
        }
    }

    private void spectrum(long from, float gain) {
        for (int i = 0; i < size; i++) {
            long at = from + i;
            padded[i] = at < 0 ? 0 : ring[(int) (at & ring.length - 1)] * window[i];
        }
        fft.magnitudes(padded, mags);
        float[] source = mags;
        if (binStep != 1) {
            for (int k = 0; k < spectrum.length; k++) {
                double at = k * binStep;
                int i = (int) at;
                float f = (float) (at - i);
                spectrum[k] = i + 1 < mags.length ? mags[i] + (mags[i + 1] - mags[i]) * f : 0;
            }
            source = spectrum;
        }
        float[] x = past[0][frame % 3];
        float level = gain * magnitude;
        for (int b = 0; b < BANDS; b++) {
            float s = 0;
            float[] f = filter[b];
            for (int k = 0; k < f.length; k++) s += f[k] * source[low[b] + k];
            x[b + 1] = (float) Math.log10(1 + s * level);
        }
        convolve(0, past[1][frame % 3], WIDTH[0] + 2, 1);
        convolve(1, last, WIDTH[1], 0);
        pool(last, WIDTH[1], OUT[1], 0, past[2][frame % 3], WIDTH[2] + 2, 1, false);
        convolve(2, past[3][frame % 3], WIDTH[2] + 2, 1);
        convolve(3, last, WIDTH[3], 0);
        pool(last, WIDTH[3], OUT[3], 1, flat, 64, 0, true);
        if (frame >= MARGIN) think();
    }

    private void convolve(int layer, float[] to, int stride, int start) {
        int width = WIDTH[layer], step = width + 2, in = IN[layer];
        float[] x = past[layer][(frame + 1) % 3], y = past[layer][(frame + 2) % 3], z = past[layer][frame % 3], k = w.kernel[layer];
        for (int o = 0, q = 0; o < OUT[layer]; o++) {
            int row = o * stride + start;
            Arrays.fill(to, row, row + width, w.bias[layer][o]);
            for (int i = 0; i < in; i++, q += 9) filter(x, y, z, i * step, k, q, to, row, width);
            float scale = w.scale[layer][o], shift = w.shift[layer][o];
            for (int f = row; f < row + width; f++) to[f] = Math.max(to[f], 0) * scale + shift;
        }
    }

    private static void filter(float[] x, float[] y, float[] z, int a, float[] k, int q, float[] to, int row, int width) {
        float x0 = k[q], x1 = k[q + 1], x2 = k[q + 2], y0 = k[q + 3], y1 = k[q + 4], y2 = k[q + 5], z0 = k[q + 6], z1 = k[q + 7], z2 = k[q + 8];
        for (int f = 0; f < width; f++) {
            to[row + f] += x0 * x[a + f] + x1 * x[a + f + 1] + x2 * x[a + f + 2]
                + y0 * y[a + f] + y1 * y[a + f + 1] + y2 * y[a + f + 2]
                + z0 * z[a + f] + z1 * z[a + f + 1] + z2 * z[a + f + 2];
        }
    }

    private static void pool(float[] from, int width, int channels, int pad, float[] to, int stride, int start, boolean turned) {
        int out = (width + 2) / 3;
        for (int c = 0; c < channels; c++) for (int f = 0; f < out; f++) {
            float m = Float.NEGATIVE_INFINITY;
            for (int k = Math.max(0, 3 * f - pad); k < Math.min(width, 3 * f - pad + 3); k++) m = Math.max(m, from[c * width + k]);
            to[turned ? f * channels + c : c * stride + start + f] = m;
        }
    }

    private void think() {
        for (int s = 0; s < 2; s++) {
            float[] into = first[s][waiting];
            System.arraycopy(w.inputBias[0][s], 0, into, 0, GATES);
            Ear.multiply(flat, w.input[0][s], into);
        }
        waiting++;
        int allowed = budget, block = allowed >= 2 * BLOCK ? BLOCK : 2, extra = Math.max(0, Math.min(MOST, allowed - block));
        if (waiting >= block + extra) decide(block, waiting - block);
    }

    private void decide(int block, int extra) {
        int count = block + extra;
        for (int l = 0; l < LAYERS; l++) {
            for (int s = 0; s < 2; s++) {
                System.arraycopy(h[l], 0, cell, 0, UNITS);
                if (s == 1) Arrays.fill(cell, 0);
                for (int i = 0; i < count; i++) {
                    int t = s == 0 ? i : count - 1 - i;
                    float[] in = first[s][t];
                    if (l > 0) {
                        in = gates;
                        System.arraycopy(w.inputBias[l][s], 0, in, 0, GATES);
                        Ear.multiply(below[t], w.input[l][s], in);
                    }
                    step(in, w.state[l][s], w.stateBias[l][s]);
                    System.arraycopy(cell, 0, above[t], s * UNITS, UNITS);
                    if (s == 0 && t == block - 1) System.arraycopy(cell, 0, h[l], 0, UNITS);
                }
            }
            for (int t = 0; t < count; t++) System.arraycopy(above[t], 0, below[t], 0, 2 * UNITS);
        }
        for (int t = 0; t < block; t++) {
            System.arraycopy(w.outBias, 0, answer, 0, HEARD);
            Ear.multiply(below[t], w.out, answer);
            int at = done % KEEP;
            logit[Hit.KICK][at] = answer[0]; logit[Hit.SNARE][at] = answer[1] + LIFT;
            logit[Hit.HAT][at] = Math.max(answer[2], answer[3]) + LIFT;
            ahead[at] = Math.min(extra, 6);
            done++;
        }
        for (int s = 0; s < 2; s++) for (int t = 0; t < extra; t++) System.arraycopy(first[s][t + block], 0, first[s][t], 0, GATES);
        waiting = extra;
    }

    private void step(float[] in, float[] m, float[] bias) {
        System.arraycopy(bias, 0, memory, 0, GATES);
        Ear.multiply(cell, m, memory);
        for (int u = 0; u < UNITS; u++) {
            float reset = Curve.sigmoid(in[u] + memory[u]), keep = Curve.sigmoid(in[UNITS + u] + memory[UNITS + u]);
            float fresh = 2 * Curve.sigmoid(2 * (in[2 * UNITS + u] + reset * memory[2 * UNITS + u])) - 1;
            cell[u] = fresh + (cell[u] - fresh) * keep;
        }
    }

    private double frameAt(double sample) { return (sample - base) / hop; }

    boolean knows(double sample) { return frameAt(sample) + 1 < done; }

    boolean covers(double sample) { return frameAt(sample) >= SETTLE; }

    float hear(int kind, double sample) {
        double at = frameAt(sample);
        int i = (int) at;
        float a = logit[kind][i % KEEP], b = logit[kind][(i + 1) % KEEP];
        return a + (b - a) * (float) (at - i);
    }

    float share(double sample) { return .35f + .05f * ahead[(int) frameAt(sample) % KEEP]; }
}
