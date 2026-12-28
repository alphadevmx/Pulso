package studio.alpha.pulso.dsp;

import java.util.Random;

public final class Analyzer {
    static final int SIZE = 2048, HOP = 512, LOOKAHEAD = 4;
    private static final float[] SPACING = { .085f, .06f, .045f };
    private static final int BANDS = 42, LAG = 2;

    public final Timeline timeline;
    public final float sampleRate;
    private final float hopRate, swellUp, swellDown, energyEase, toneEase, drumsEase, presenceEase;

    private final float[] ring = new float[SIZE], frame = new float[SIZE], windowed = new float[SIZE], mags = new float[SIZE / 2];
    private final float[] window = new float[SIZE];
    private final Fft fft = new Fft(SIZE);
    private final Features front;
    final float[] features = new float[Features.COUNT];
    private int ringPos, pending;
    private long samples;

    private final int[] bandLo = new int[BANDS], bandHi = new int[BANDS];
    private final float[] centre = new float[BANDS], tilt = new float[BANDS];
    private final float[][] logs = new float[4][BANDS];
    private final float[] flux = new float[BANDS];
    private final int[] subSpan, deepSpan, lowSpan, noiseSpan, bodySpan, edgeSpan, chordSpan, airSpan, brightSpan, pluckSpan;
    private float gain = 30;

    private final RoleDetector pulse, hit, spark;
    private final Tempo tempo;
    private final GrooveTracker grooves = new GrooveTracker();
    private final float[] pulseFlux = new float[3], hitFlux = new float[3], sparkFlux = new float[3];

    private static final int DELAY = 64;
    private final Ear ear;
    private final float[][] heard = new float[Hit.DRUMS][DELAY], small = new float[Hit.DRUMS][DELAY], rise = new float[Hit.DRUMS][DELAY];
    private final float[] usual = { .3f, .3f, .3f };
    private final int[] lastHit = { -99, -99, -99 };
    private final float[] roleP = new float[DELAY], roleS = new float[DELAY], roleT = new float[DELAY], dRise = new float[DELAY];
    private final Method[] by = new Method[DELAY];
    private Method method = Method.LIGHT;
    private Deep deep;
    private int next;
    private float kit = .5f;
    private float memory;
    private final float[] dLoud = new float[DELAY], dTone = new float[DELAY];
    private final double[] dBeat = new double[DELAY];

    private int hops = -1;
    private float kickEnv, snareEnv, hatEnv, kickAim, snareAim, hatAim;
    private float loudHigh = 1e-3f, loudLow = 1e-3f, swell, energy, tone = .5f, drums = .5f;
    private double flow;
    private float presence, noteAim, noteEnv;

    public Analyzer(float sampleRate, Ear.Weights weights) {
        ear = weights == null ? null : new Ear(weights);
        this.sampleRate = sampleRate;
        hopRate = sampleRate / HOP;
        swellUp = ease(.14f); swellDown = ease(.42f); energyEase = ease(2.4f);
        toneEase = ease(.38f); drumsEase = ease(.8f); presenceEase = ease(.7f);
        front = new Features(sampleRate, SIZE);
        timeline = new Timeline(HOP / sampleRate);
        for (int i = 0; i < SIZE; i++) window[i] = (float) (.5 - .5 * Math.cos(2 * Math.PI * i / SIZE));
        double lo = 32, hi = Math.min(16500, sampleRate * .46);
        float[] edge = new float[BANDS + 1];
        for (int i = 0; i <= BANDS; i++) edge[i] = (float) (lo * Math.pow(hi / lo, i / (double) (BANDS + 1)));
        float bin = sampleRate / SIZE;
        int floor = 1;
        for (int b = 0; b < BANDS; b++) {
            int from = Math.max(floor, Math.round(edge[b] / bin)), to = Math.max(from + 1, Math.round(edge[b + 1] / bin));
            bandLo[b] = from;
            bandHi[b] = Math.min(to, SIZE / 2);
            floor = to;
            centre[b] = (from + to - 1) * .5f * bin;
            tilt[b] = 1 + centre[b] / 900f;
        }
        subSpan = span(48, 118);
        deepSpan = span(30, 68);
        lowSpan = span(80, 165);
        noiseSpan = span(2200, 7500);
        bodySpan = span(170, 420);
        edgeSpan = span(900, 3600);
        chordSpan = span(240, 1500);
        airSpan = span(7500, 15500);
        brightSpan = span(4800, 9500);
        pluckSpan = span(2800, 6000);
        pulse = new RoleDetector(new float[] { 1.15f, 1f, .45f }, .72f, hopRate);
        hit = new RoleDetector(new float[] { 1.25f, 1f, .7f }, .8f, hopRate);
        spark = new RoleDetector(new float[] { 1.2f, 1f, .6f }, .55f, hopRate);
        tempo = new Tempo(hopRate);
    }

    public Analyzer(float sampleRate, Ear.Weights weights, Analyzer from) {
        this(sampleRate, weights);
        if (from == null || from.sampleRate != sampleRate) return;
        pulse.carry(from.pulse); hit.carry(from.hit); spark.carry(from.spark); tempo.carry(from.tempo);
        gain = from.gain; loudHigh = from.loudHigh; loudLow = from.loudLow;
        swell = from.swell; energy = from.energy; tone = from.tone; drums = from.drums; flow = from.flow; kit = from.kit; memory = from.memory;
        System.arraycopy(from.usual, 0, usual, 0, usual.length);
    }

    public void use(Method wanted, Deep.Weights weights, float lead) {
        method = ear == null ? Method.CLASSIC : wanted;
        boolean late = lead > 0 && lead < (deep == null ? .28f : .26f);
        if (weights == null || late || !method.needsDeep()) deep = null;
        else if (deep == null && sampleRate >= 22050) deep = new Deep(weights, sampleRate, samples);
        if (deep != null && lead > 0) deep.lead(lead);
    }

    public static boolean warm(Deep.Weights weights) {
        Deep trial = new Deep(weights, 44100, 0);
        float[] noise = new float[4410];
        Random random = new Random(1);
        for (int i = 0; i < noise.length; i++) noise[i] = random.nextFloat() - .5f;
        long end = System.nanoTime() + 6_000_000_000L, best = Long.MAX_VALUE;
        for (int quick = 0; quick < 5 && System.nanoTime() < end;) {
            long start = System.nanoTime();
            trial.push(noise, 0, noise.length, .13f);
            long spent = System.nanoTime() - start;
            best = Math.min(best, spent);
            quick = spent < 30_000_000L ? quick + 1 : 0;
        }
        return best < 80_000_000L;
    }

    public double hopAt(double sample) { return (sample - SIZE / 2.0) / HOP; }

    public void process(float[] mono, int offset, int count) {
        while (count > 0) {
            int n = Math.min(count, Math.min(HOP - pending, SIZE - ringPos));
            if (deep != null) deep.push(mono, offset, n, loudHigh);
            samples += n;
            System.arraycopy(mono, offset, ring, ringPos, n);
            ringPos = (ringPos + n) & (SIZE - 1);
            pending += n; offset += n; count -= n;
            if (pending == HOP) {
                pending = 0;
                if (samples >= SIZE) hop();
            }
        }
    }

    private void hop() {
        System.arraycopy(ring, ringPos, frame, 0, SIZE - ringPos);
        System.arraycopy(ring, 0, frame, SIZE - ringPos, ringPos);
        float power = 0;
        for (int i = 0; i < SIZE; i++) {
            windowed[i] = frame[i] * window[i];
            power += windowed[i] * windowed[i];
        }
        float rms = (float) Math.sqrt(power / SIZE);
        fft.magnitudes(windowed, mags);
        hops++;
        follow(rms);
        front.compute(frame, mags, gain, features);
        analyse(rms);
    }

    private void follow(float rms) {
        loudHigh = Math.max(rms, loudHigh + (rms - loudHigh) * .0022f);
        float level = Math.max(loudHigh, .004f);
        gain += (9f / level - gain) * (hops < 40 ? .5f : .05f);
    }

    private void analyse(float rms) {
        float[] now = logs[hops & 3], before = logs[(hops - LAG) & 3];
        float weighted = 0, total = 1e-6f, rising = 0;
        for (int b = 0; b < BANDS; b++) {
            float s = 0;
            for (int k = bandLo[b]; k < bandHi[b]; k++) s += mags[k];
            s = s / (bandHi[b] - bandLo[b]) * tilt[b];
            now[b] = (float) Math.log1p(s * gain);
            if (centre[b] > 180 && centre[b] < 4500) { weighted += s * b; total += s; }
        }
        for (int b = 0; b < BANDS; b++) {
            float ref = before[b];
            if (b > 0) ref = Math.max(ref, before[b - 1]);
            if (b + 1 < BANDS) ref = Math.max(ref, before[b + 1]);
            float d = hops < LAG + 1 ? 0 : Math.max(0, now[b] - ref);
            flux[b] = d;
            rising += d;
        }
        pulseFlux[0] = mean(subSpan); pulseFlux[1] = mean(deepSpan); pulseFlux[2] = mean(lowSpan);
        float noise = mean(noiseSpan), body = mean(bodySpan);
        hitFlux[0] = (float) Math.sqrt(noise * (body + .15f * noise)); hitFlux[1] = mean(edgeSpan); hitFlux[2] = .8f * mean(chordSpan);
        float air = mean(airSpan);
        sparkFlux[0] = air; sparkFlux[1] = mean(brightSpan); sparkFlux[2] = mean(pluckSpan);
        pulse.push(pulseFlux); hit.push(hitFlux); spark.push(sparkFlux);

        int in = hops & (DELAY - 1);
        dLoud[in] = rms;
        dTone[in] = weighted / total;
        dRise[in] = rising / BANDS;
        rise[Hit.KICK][in] = pulseFlux[0] + .5f * pulseFlux[1]; rise[Hit.SNARE][in] = noise + .5f * body;
        rise[Hit.HAT][in] = air + .5f * sparkFlux[1];
        int back = (hops - LOOKAHEAD) & (DELAY - 1);
        if (hops >= LOOKAHEAD) roles(back);

        int ready = hops - Ear.DELAY;
        if (ready < 0) return;
        if (method != Method.CLASSIC) {
            float[] p = ear.listen(features);
            for (int k = 0; k < Hit.DRUMS; k++) small[k][ready & DELAY - 1] = p[k];
        }
        for (; next <= ready; next++) {
            double at = sampleOf(next);
            boolean covered = deep != null && deep.covers(at);
            if (covered && !deep.knows(at) && hops - next < DELAY - 8) return;
            settle(next, covered && deep.knows(at) ? at : -1);
            if (next >= 2) decide(next - 2);
        }
    }

    static double sampleOf(int hop) { return hop * (double) HOP + SIZE / 2; }

    private void settle(int hop, double sample) {
        int e = hop & DELAY - 1;
        by[e] = method == Method.CLASSIC || sample >= 0 ? method : Method.LIGHT;
        if (by[e] == Method.CLASSIC) {
            heard[Hit.KICK][e] = Math.min(1, roleP[e]); heard[Hit.SNARE][e] = Math.min(1, roleS[e]); heard[Hit.HAT][e] = Math.min(1, roleT[e]);
        } else for (int k = 0; k < Hit.DRUMS; k++) {
            float p = small[k][e];
            if (by[e] != Method.LIGHT) {
                float share = by[e] == Method.DEEP ? 1 : deep.share(sample);
                double own = Math.log(Math.max(p, 1e-4) / Math.max(1 - p, 1e-4));
                p = (float) (1 / (1 + Math.exp(-share * deep.hear(k, sample) - (1 - share) * own)));
            }
            heard[k][e] = p;
        }
        float drive = .24f * heard[Hit.KICK][e] + .24f * heard[Hit.SNARE][e] + .07f * heard[Hit.HAT][e];
        float tonal = 1 - Math.max(kit, memory);
        tempo.push(drive + dRise[e] * (.35f + .65f * tonal) + tonal * (.10f * roleP[e] + .08f * roleS[e]),
            heard[Hit.KICK][e] + 1.1f * heard[Hit.SNARE][e] + tonal * (roleP[e] + roleS[e]));
        dBeat[e] = tempo.clock();
    }

    private void roles(int at) {
        float p = pulse.hit(.45f), s = hit.hit(.5f);
        if (p > 0) hit.share();
        if (s > 0 && pulse.attacking() && !hit.standsOut(s)) s = 0;
        roleP[at] = p; roleS[at] = s; roleT[at] = spark.hit(.45f);
    }

    private int[] span(float from, float to) {
        int a = 0;
        while (a < BANDS && centre[a] < from) a++;
        int b = a;
        while (b < BANDS && centre[b] <= to) b++;
        return new int[] { a, b };
    }

    private float mean(int[] span) {
        float s = 0;
        for (int b = span[0]; b < span[1]; b++) s += flux[b];
        return span[1] == span[0] ? 0 : s / (span[1] - span[0]);
    }

    private float attack(int kind, int h) {
        if (h < 3 || h - lastHit[kind] < hopRate * SPACING[kind]) return 0;
        float[] p = heard[kind];
        int m = DELAY - 1;
        float v = p[h & m];
        if (v < by[h & m].threshold[kind] || p[h - 1 & m] > v || p[h - 2 & m] > v || p[h + 1 & m] >= v || p[h + 2 & m] >= v) return 0;
        float loud = 0;
        for (int d = -2; d <= 2; d++) loud = Math.max(loud, rise[kind][h + d & m]);
        usual[kind] += (loud - usual[kind]) * (loud > usual[kind] ? .25f : .06f);
        return Math.max(.3f, Math.min(1, loud / (usual[kind] + 1e-4f)));
    }

    private void decide(int h) {
        int in = h & (DELAY - 1), at = h & Timeline.MASK;
        float dt = 1 / hopRate;
        float rms = dLoud[in];
        boolean audible = rms > .0012f;

        loudLow += (Math.min(rms, loudHigh) - loudLow) * (rms < loudLow ? .02f : .0012f);
        float loud = audible ? clamp((rms - loudLow * .6f) / Math.max(loudHigh - loudLow * .6f, loudHigh * .35f + 1e-4f)) : 0;
        swell += (loud - swell) * (loud > swell ? swellUp : swellDown);
        energy += (loud - energy) * energyEase;
        float pitch = clamp((dTone[in] - 13f) / 12f);
        if (audible) tone += (pitch - tone) * toneEase;

        double beat = dBeat[in];
        float struck = 0;
        if (audible && kit < .22f && memory < .3f) {
            noteAim = Math.max(noteAim, Math.min(1, Math.max(roleP[in], Math.max(.85f * roleS[in], .5f * roleT[in]))));
        }
        for (int k = 0; k < Hit.DRUMS; k++) {
            float power = audible ? attack(k, h) : 0;
            if (power <= 0) continue;
            struck += k == Hit.HAT ? .35f : 1;
            lastHit[k] = h;
            timeline.add(k, h, power);
            if (k == Hit.KICK) { kickAim = Math.max(kickAim, power); grooves.hit(false, beat, power); }
            else if (k == Hit.SNARE) { snareAim = Math.max(snareAim, power); grooves.hit(true, beat, power); }
            else hatAim = Math.max(hatAim, power);
        }
        kit += (struck > 0 ? struck * .10f * (1 - kit) : 0) - kit * dt / 5f;
        memory = Math.max(kit > .6f ? kit : 0, memory * (1 - dt / 45f));
        drums += (kit - drums) * drumsEase;

        float soft = 1 - drums, length = (float) Math.min(.75, Math.max(.3, tempo.periodHops() / hopRate));
        kickEnv = envelope(kickEnv, kickAim, .012f + .07f * soft, length * (.34f + .4f * soft));
        snareEnv = envelope(snareEnv, snareAim, .010f + .06f * soft, length * (.30f + .4f * soft));
        hatEnv = envelope(hatEnv, hatAim, .006f, .065f + .09f * soft);
        kickAim = release(kickAim, kickEnv); snareAim = release(snareAim, snareEnv); hatAim = release(hatAim, hatEnv);
        noteEnv = envelope(noteEnv, noteAim, .035f, .40f);
        noteAim = release(noteAim, noteEnv);

        grooves.tick(beat, tempo.trust(), drums);
        flow += dt * (audible ? .16f + .42f * energy + .30f * swell + 1.05f * kickEnv * (.35f + .65f * drums) : .05f);

        presence += (rms - presence) * presenceEase;
        Timeline o = timeline;
        o.level[at] = presence; o.note[at] = noteEnv;
        o.kick[at] = kickEnv; o.snare[at] = snareEnv; o.hat[at] = hatEnv;
        o.swell[at] = swell; o.energy[at] = energy; o.tone[at] = tone;
        o.drums[at] = drums; o.trust[at] = tempo.trust(); o.bpm[at] = tempo.bpm();
        o.flow[at] = flow; o.beat[at] = beat - grooves.downbeat();
        o.groove[at] = (byte) grooves.groove().ordinal();
        o.last = h;
    }

    private float envelope(float value, float aim, float attack, float decay) {
        return aim > value ? value + (aim - value) * ease(attack) : value * (float) Math.exp(-1 / (hopRate * decay));
    }
    private static float release(float aim, float value) { return value >= aim * .93f ? 0 : aim; }
    private float ease(float seconds) { return 1 - (float) Math.exp(-1 / (hopRate * seconds)); }
    private static float clamp(float v) { return v < 0 ? 0 : Math.min(v, 1); }
}
