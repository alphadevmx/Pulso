package studio.alpha.pulso.dsp;

import java.util.Arrays;

final class RoleDetector {
    private static final int PEAKS = 40;
    private final int recipes;
    private final float[] prior;
    private final float quantile;
    private final float[][] peaks;
    private final int[][] peakHop;
    private final int[] peakCount;
    private final float[] level, reference, score;
    private final float[] sorted = new float[PEAKS];
    private final int memoryHops;
    private int active;
    private final float[] shared, sharedSpread;

    private final float[][] recent;
    private int hop = -1;

    RoleDetector(float[] prior, float quantile, float hopRate) {
        this.prior = prior;
        this.quantile = quantile;
        recipes = prior.length;
        peaks = new float[recipes][PEAKS];
        peakHop = new int[recipes][PEAKS];
        peakCount = new int[recipes];
        level = new float[recipes];
        reference = new float[recipes];
        score = new float[recipes];
        shared = new float[recipes];
        sharedSpread = new float[recipes];
        Arrays.fill(shared, .4f);
        Arrays.fill(sharedSpread, .1f);
        recent = new float[recipes][16];
        memoryHops = (int) (12 * hopRate);
    }

    void carry(RoleDetector from) {
        System.arraycopy(from.reference, 0, reference, 0, recipes);
        System.arraycopy(from.level, 0, level, 0, recipes);
        System.arraycopy(from.score, 0, score, 0, recipes);
        System.arraycopy(from.shared, 0, shared, 0, recipes);
        System.arraycopy(from.sharedSpread, 0, sharedSpread, 0, recipes);
        active = from.active;
    }

    void push(float[] flux) {
        hop++;
        for (int r = 0; r < recipes; r++) {
            recent[r][hop & 15] = flux[r];
            level[r] += (flux[r] - level[r]) * .02f;
            int c = hop - Analyzer.LOOKAHEAD;
            if (c < 3 || !isPeak(r, c)) continue;
            float v = recent[r][c & 15];
            if (v < level[r] * 1.15f + .012f) continue;
            int slot = peakCount[r]++ % PEAKS;
            peaks[r][slot] = v;
            peakHop[r][slot] = c;
            learn(r, c);
        }
        if ((hop & 31) == 0) choose();
    }

    private boolean isPeak(int r, int c) {
        float v = recent[r][c & 15];
        for (int d = 1; d <= Analyzer.LOOKAHEAD; d++) {
            if (recent[r][(c + d) & 15] > v) return false;
            if (recent[r][(c - d) & 15] >= v) return false;
        }
        return true;
    }

    private void learn(int r, int now) {
        int n = 0;
        for (int i = Math.min(PEAKS, peakCount[r]) - 1; i >= 0; i--) {
            if (now - peakHop[r][i] < memoryHops) sorted[n++] = peaks[r][i];
        }
        if (n == 0) return;
        Arrays.sort(sorted, 0, n);
        float q = sorted[Math.min(n - 1, (int) (n * quantile))];
        reference[r] = n < 5 ? Math.max(reference[r] * .8f, q) : reference[r] + (q - reference[r]) * .25f;
    }

    private void choose() {
        int best = active;
        for (int r = 0; r < recipes; r++) {
            float contrast = reference[r] / (level[r] + .01f);
            float s = reference[r] * Math.min(contrast, 12f) * prior[r]
                * (1 + 1.6f * Math.min(1, sharedSpread[r] / (shared[r] + .15f)));
            score[r] += (s - score[r]) * .12f;
            if (score[r] > score[best]) best = r;
        }
        if (score[best] > score[active] * 1.3f) active = best;
    }

    float hit(float threshold) {
        int c = hop - Analyzer.LOOKAHEAD;
        if (c < 3 || reference[active] <= 0) return 0;
        float v = recent[active][c & 15];
        if (v < level[active] * 1.7f + .02f || !isPeak(active, c)) return 0;
        float s = v / reference[active];
        return s < threshold ? 0 : Math.min(s, 1.35f);
    }

    void share() {
        for (int r = 0; r < recipes; r++) {
            float v = Math.min(1.3f, around(r));
            sharedSpread[r] += (Math.abs(v - shared[r]) - sharedSpread[r]) * .1f;
            shared[r] += (v - shared[r]) * .1f;
        }
    }

    boolean standsOut(float strength) {
        float margin = Math.max(.03f, .27f - 1.25f * sharedSpread[active]);
        return strength > .74f && strength > Math.min(.97f, shared[active]) + margin;
    }

    private float around(int r) {
        int c = hop - Analyzer.LOOKAHEAD;
        if (c < 3 || reference[r] <= 0) return 0;
        float m = 0;
        for (int d = -3; d <= 2; d++) m = Math.max(m, recent[r][(c + d) & 15]);
        return m / reference[r];
    }

    boolean attacking() {
        int c = hop - Analyzer.LOOKAHEAD;
        if (c < 3 || reference[active] <= 0) return false;
        for (int d = -3; d <= 3; d++) if (recent[active][(c + d) & 15] > reference[active] * .5f) return true;
        return false;
    }
}
