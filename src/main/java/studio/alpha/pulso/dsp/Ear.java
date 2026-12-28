package studio.alpha.pulso.dsp;

import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;

public final class Ear {
    static final int DELAY = 6;

    public static final class Weights {
        private static final int MAGIC = 0x50554C32;
        final int channels;
        final int[] dilation;
        final float[] mean, scale, inBias, outBias, out;
        final float[][] in = new float[3][];
        final float[][][] kernel;
        final float[][] bias;

        public Weights(InputStream raw) throws IOException {
            DataInputStream d = new DataInputStream(raw);
            if (d.readInt() != MAGIC || d.readInt() != Features.COUNT) throw new IOException("Unexpected model");
            channels = d.readInt();
            dilation = new int[d.readInt()];
            for (int i = 0; i < dilation.length; i++) dilation[i] = d.readInt();
            mean = read(d, Features.COUNT); scale = read(d, Features.COUNT);
            for (int k = 0; k < 3; k++) in[k] = read(d, Features.COUNT * channels);
            inBias = read(d, channels);
            kernel = new float[dilation.length][3][]; bias = new float[dilation.length][];
            for (int i = 0; i < dilation.length; i++) {
                for (int k = 0; k < 3; k++) kernel[i][k] = read(d, channels * channels);
                bias[i] = read(d, channels);
            }
            out = read(d, channels * Hit.KINDS); outBias = read(d, Hit.KINDS);
        }
    }

    static float[] read(DataInputStream d, int n) throws IOException {
        float step = d.readFloat();
        float[] v = new float[n];
        for (int i = 0; i < n; i++) v[i] = d.readShort() * step;
        return v;
    }

    private final Weights w;
    private final float[][] input = new float[4][];
    private final float[][][] past;
    private final float[] now, sum;
    private final float[] answer = new float[Hit.DRUMS];
    private int hop;

    Ear(Weights weights) {
        w = weights;
        for (int i = 0; i < 4; i++) input[i] = new float[Features.COUNT];
        past = new float[w.dilation.length][][];
        for (int i = 0; i < past.length; i++) past[i] = new float[2 * w.dilation[i] + 1][w.channels];
        now = new float[w.channels]; sum = new float[w.channels];
    }

    float[] listen(float[] features) {
        float[] x = input[hop & 3];
        for (int i = 0; i < x.length; i++) x[i] = (features[i] - w.mean[i]) * w.scale[i];
        System.arraycopy(w.inBias, 0, now, 0, now.length);
        for (int k = 0; k < 3; k++) if (hop >= 2 - k) multiply(input[(hop - 2 + k) & 3], w.in[k], now);
        for (int c = 0; c < now.length; c++) if (now[c] < 0) now[c] = 0;

        for (int i = 0; i < past.length; i++) {
            float[][] ring = past[i];
            int size = ring.length, d = w.dilation[i];
            System.arraycopy(now, 0, ring[hop % size], 0, now.length);
            System.arraycopy(w.bias[i], 0, sum, 0, sum.length);
            for (int k = 0; k < 3; k++) {
                int at = hop - (2 - k) * d;
                if (at >= 0) multiply(ring[at % size], w.kernel[i][k], sum);
            }
            for (int c = 0; c < now.length; c++) if (sum[c] > 0) now[c] += sum[c];
        }
        hop++;
        for (int k = 0; k < answer.length; k++) {
            float s = w.outBias[k];
            for (int c = 0; c < now.length; c++) s += now[c] * w.out[c * Hit.KINDS + k];
            answer[k] = (float) (1 / (1 + Math.exp(-s)));
        }
        return answer;
    }

    static void multiply(float[] x, float[] m, float[] into) {
        int n = into.length, found = 0, a = 0, b = 0, c = 0;
        float p = 0, q = 0, r = 0;
        for (int i = 0, row = 0; i < x.length; i++, row += n) {
            float s = x[i];
            if (s == 0) continue;
            if (found == 0) { a = row; p = s; found = 1; }
            else if (found == 1) { b = row; q = s; found = 2; }
            else if (found == 2) { c = row; r = s; found = 3; }
            else {
                for (int o = 0; o < n; o++) into[o] = into[o] + p * m[a + o] + q * m[b + o] + r * m[c + o] + s * m[row + o];
                found = 0;
            }
        }
        if (found > 0) add(p, m, a, into);
        if (found > 1) add(q, m, b, into);
        if (found > 2) add(r, m, c, into);
    }

    private static void add(float v, float[] m, int row, float[] into) {
        for (int o = 0; o < into.length; o++) into[o] += v * m[row + o];
    }
}
