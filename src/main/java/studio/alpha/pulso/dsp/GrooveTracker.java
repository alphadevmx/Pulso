package studio.alpha.pulso.dsp;

final class GrooveTracker {
    private final float[] low = new float[16], mid = new float[16];
    private double lastBar;
    private Groove current = Groove.FLOW, candidate = Groove.FLOW;
    private int votes;
    private int downbeat;

    Groove groove() { return current; }
    int downbeat() { return downbeat; }

    void hit(boolean isMid, double beat, float strength) {
        int step = (int) Math.floorMod(Math.round(beat * 4), 16L);
        (isMid ? mid : low)[step] += strength;
    }

    void tick(double beat, float trust, float drums) {
        if (beat - lastBar < 4) { if (beat < lastBar) lastBar = beat; return; }
        lastBar = beat;
        Groove found = trust < .22f ? Groove.FLOW : drums < .36f ? Groove.ACOUSTIC : match();
        for (int i = 0; i < 16; i++) { low[i] *= .8f; mid[i] *= .8f; }
        if (found == current) { votes = 0; return; }
        if (found != candidate) { candidate = found; votes = 0; }
        if (++votes >= 2) { current = found; votes = 0; }
    }

    private Groove match() {
        float lowSum = 1e-3f, midSum = 1e-3f;
        for (int i = 0; i < 16; i++) { lowSum += low[i]; midSum += mid[i]; }
        float bestBack = 0, bestHalf = 0, bestBow = 0; int back = 0, half = 0, bow = 0;
        for (int o = 0; o < 4; o++) {
            int s = o * 4;
            float b2 = mid[s + 4 & 15], b4 = mid[s + 12 & 15], b3 = mid[s + 8 & 15], b1 = mid[s];
            float backbeat = (Math.min(b2, b4) * 2 - .5f * (b1 + b3)) / midSum + .15f * low[s] / lowSum;
            float halftime = (b3 - .8f * (b1 + b2 + b4)) / midSum + .15f * low[s] / lowSum;
            float dembow = (Math.min(mid[s + 3 & 15], mid[s + 11 & 15]) * 2 + Math.min(mid[s + 6 & 15], mid[s + 14 & 15]) * 2
                - .5f * (b1 + b2 + b3 + b4)) / midSum;
            if (backbeat > bestBack) { bestBack = backbeat; back = o; }
            if (halftime > bestHalf) { bestHalf = halftime; half = o; }
            if (dembow > bestBow) { bestBow = dembow; bow = o; }
        }
        float onBeat = 4 * Math.min(Math.min(low[0], low[4]), Math.min(low[8], low[12])) / lowSum;
        if (bestBow > .5f && bestBow > bestBack) { downbeat = bow; return Groove.DEMBOW; }
        if (onBeat > .5f) { downbeat = back; return Groove.FOUR_FLOOR; }
        if (bestHalf > .38f && bestHalf > bestBack) { downbeat = half; return Groove.HALF_TIME; }
        downbeat = back;
        return Groove.BACKBEAT;
    }
}
