package studio.alpha.pulso.dsp;

final class Tempo {
    private static final int SIZE = 1024, MASK = SIZE - 1;
    private final float[] onset = new float[SIZE];
    private final float[] accent = new float[SIZE];
    private final float[] work = new float[SIZE];
    private final float[] ac;
    private final float rate;
    private final int minLag, maxLag, window, every;
    private int count;
    private double period, clock;
    private float trust;
    private int stable;

    Tempo(float hopRate) {
        rate = hopRate;
        minLag = (int) Math.floor(rate * 60 / 210);
        maxLag = (int) Math.ceil(rate * 60 / 55);
        window = Math.min(SIZE - 8, (int) (rate * 7.5f));
        every = (int) (rate * .4f);
        ac = new float[Math.min(window - 60, maxLag * 4 + 4)];
        period = rate * .5;
    }

    void carry(Tempo from) { period = from.period; trust = from.trust * .5f; }

    float bpm() { return trust < .05f ? 0 : (float) (60 * rate / period); }
    float trust() { return trust; }
    double periodHops() { return period; }
    double clock() { return clock; }

    void push(float value, float stress) {
        accent[count & MASK] = stress;
        onset[count++ & MASK] = value;
        clock += 1 / period;
        if (count > rate * 2.2f && count % every == 0) update();
    }

    private void update() {
        int n = Math.min(count, window), start = count - n;
        float mean = 0;
        for (int i = 0; i < n; i++) mean += onset[(start + i) & MASK];
        mean /= n;
        float slow = mean;
        for (int i = 0; i < n; i++) {
            float v = onset[(start + i) & MASK];
            slow += (v - slow) * .03f;
            float d = Math.max(0, v - slow);
            work[i] = d;
        }
        float dc = 0;
        for (int i = 0; i < n; i++) dc += work[i];
        dc /= n;
        float zero = 1e-6f;
        for (int i = 0; i < n; i++) { work[i] -= dc; zero += work[i] * work[i]; }
        zero /= n;
        int lags = Math.min(ac.length, n - 40);
        for (int lag = minLag / 2; lag < lags; lag++) {
            float s = 0;
            for (int i = lag; i < n; i++) s += work[i] * work[i - lag];
            ac[lag] = s / (n - lag) / zero;
        }
        int best = -1;
        float bestScore = 0, bestRaw = 0;
        for (int lag = minLag; lag <= maxLag && lag + 1 < lags; lag++) {
            float raw = near(lag, 1, lags), weight = 1;
            float two = near(lag, 2, lags), three = near(lag, 3, lags), four = near(lag, 4, lags);
            if (!Float.isNaN(two)) { raw += .7f * two; weight += .7f; }
            if (!Float.isNaN(three)) { raw += .3f * three; weight += .3f; }
            if (!Float.isNaN(four)) { raw += .6f * four; weight += .6f; }
            raw /= weight;
            double octave = Math.log(60 * rate / lag / 116) / Math.log(2);
            float score = raw * (float) Math.exp(-.5 * octave * octave / (.62 * .62));
            if (trust > .2f && Math.abs(lag - period) < period * .05) score *= 1.18f;
            if (score > bestScore) { bestScore = score; best = lag; bestRaw = raw; }
        }
        float target = best < 0 ? 0 : clamp((bestRaw - .06f) / .30f);
        trust += (target - trust) * (target > trust ? .45f : .22f);
        if (best < 0) return;

        double fine = refine(best, lags);
        boolean jump = Math.abs(fine - period) > period * .06;
        if (jump) {
            if (++stable < 3 && trust > .35f) return;
            period = fine;
        } else period += (fine - period) * .3;
        stable = 0;

        int bins = Math.max(8, (int) Math.round(period));
        double bestPhase = 0; float bestSum = -1e9f;
        for (int p = 0; p < bins; p++) {
            float s = 0, w = 1;
            for (double t = n - 1 - p; t >= 1; t -= period) {
                int i = (int) t; float f = (float) (t - i);
                float here = beatWeight(start + i) * (1 - f) + (i + 1 < n ? beatWeight(start + i + 1) : 0) * f;
                s += w * here;
                w *= .93f;
            }
            if (s > bestSum) { bestSum = s; bestPhase = p; }
        }
        double beatsAgo = bestPhase / period;
        double error = (clock - beatsAgo) - Math.rint(clock - beatsAgo);
        clock -= error * (jump || Math.abs(error) > .3 && trust < .4f ? 1 : .35);
    }

    private float beatWeight(int index) { return accent[index & MASK] + 1.2f * onset[index & MASK]; }

    private float near(int lag, int times, int lags) {
        int c = lag * times;
        if (c + 2 >= lags) return Float.NaN;
        float m = ac[c];
        for (int d = 1; d < times; d++) m = Math.max(m, Math.max(ac[c - d], c + d < lags ? ac[c + d] : -1));
        return m;
    }

    private double refine(int lag, int lags) {
        double value = lag;
        for (int times = 1; times <= 4; times <<= 1) {
            int c = (int) Math.round(value * times), r = times == 1 ? 1 : 2;
            if (c + r + 1 >= lags || c - r - 1 < 1) break;
            int top = c;
            for (int i = c - r; i <= c + r; i++) if (ac[i] > ac[top]) top = i;
            float a = ac[top - 1], b = ac[top], d = ac[top + 1], q = a - 2 * b + d;
            double shift = q < 0 ? .5 * (a - d) / q : 0;
            value = (top + Math.max(-.5, Math.min(.5, shift))) / times;
        }
        return value >= minLag * .8 && value <= maxLag * 1.2 ? value : lag;
    }

    private static float clamp(float v) { return v < 0 ? 0 : Math.min(v, 1); }
}
