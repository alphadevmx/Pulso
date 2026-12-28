package studio.alpha.pulso.dsp;

final class Fft {
    private final int half;
    private final float[] cos, sin, re, im, cosN, sinN;
    private final int[] reverse;

    Fft(int size) {
        half = size / 2;
        cos = new float[half]; sin = new float[half];
        re = new float[half]; im = new float[half];
        cosN = new float[half]; sinN = new float[half];
        reverse = new int[half];
        for (int mid = 1; mid < half; mid <<= 1) {
            int step = half / (2 * mid);
            for (int k = 0; k < mid; k++) {
                cos[mid + k] = (float) Math.cos(-2 * Math.PI * (k * step) / half);
                sin[mid + k] = (float) Math.sin(-2 * Math.PI * (k * step) / half);
            }
        }
        for (int i = 0; i < half; i++) {
            cosN[i] = (float) Math.cos(-2 * Math.PI * i / size);
            sinN[i] = (float) Math.sin(-2 * Math.PI * i / size);
        }
        int bits = Integer.numberOfTrailingZeros(half);
        for (int i = 0; i < half; i++) reverse[i] = Integer.reverse(i) >>> (32 - bits);
    }

    void magnitudes(float[] input, float[] out) {
        final float[] re = this.re, im = this.im, cos = this.cos, sin = this.sin;
        final int half = this.half;
        for (int i = 0; i < half; i++) {
            int j = reverse[i];
            re[j] = input[2 * i];
            im[j] = input[2 * i + 1];
        }
        for (int a = 0; a < half; a += 2) {
            float ar = re[a], ai = im[a], br = re[a + 1], bi = im[a + 1];
            re[a] = ar + br; im[a] = ai + bi;
            re[a + 1] = ar - br; im[a + 1] = ai - bi;
        }
        for (int mid = 2; mid < half; mid <<= 1) {
            for (int i = 0; i < half; i += 2 * mid) {
                for (int k = 0; k < mid; k++) {
                    int a = i + k, b = a + mid;
                    float c = cos[mid + k], s = sin[mid + k], br = re[b], bi = im[b], ar = re[a], ai = im[a];
                    float xr = br * c - bi * s, xi = br * s + bi * c;
                    re[b] = ar - xr; im[b] = ai - xi;
                    re[a] = ar + xr; im[a] = ai + xi;
                }
            }
        }
        float scale = 1f / half;
        for (int k = 0; k < half; k++) {
            int m = half - k & half - 1;
            float kr = re[k], ki = im[k], mr = re[m], mi = im[m];
            float er = .5f * (kr + mr), ei = .5f * (ki - mi), or = .5f * (ki + mi), oi = -.5f * (kr - mr);
            float c = cosN[k], s = sinN[k];
            float xr = er + or * c - oi * s, xi = ei + or * s + oi * c;
            out[k] = (float) Math.sqrt(xr * xr + xi * xi) * scale;
        }
    }
}
